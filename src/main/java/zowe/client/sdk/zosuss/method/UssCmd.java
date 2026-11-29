/*
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License v2.0 which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Copyright Contributors to the Zowe Project.
 */
package zowe.client.sdk.zosuss.method;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import zowe.client.sdk.core.SshConnection;
import zowe.client.sdk.rest.RestConstant;
import zowe.client.sdk.utility.ValidateUtils;
import zowe.client.sdk.utility.WaitUtil;
import zowe.client.sdk.zosuss.exception.UssCmdException;
import zowe.client.sdk.zosuss.response.UssCmdResponse;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.SocketTimeoutException;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * UssCmd Class provides a way to execute USS commands via ssh connection
 * <p>
 * The underlying SSH session verifies the z/OS host's SSH host key against the current user's
 * default known_hosts file inside their home directory ({@code .ssh/known_hosts}, e.g.,
 * {@code ~/.ssh/known_hosts} on Unix or {@code %USERPROFILE%\.ssh\known_hosts} on Windows)
 * and rejects unknown or changed host keys (StrictHostKeyChecking=yes). This means the
 * target host's key must already be present in that known_hosts file (for example, by
 * connecting once with a standard ssh client, or via {@code ssh-keyscan}) before
 * {@link #issueCommand(String, int)} will succeed.
 * <p>
 * If host key verification cannot be satisfied and the risk is understood, set the system property
 * "zowe.sdk.allow.insecure.connection" to {@code true} (the same opt-in used elsewhere in the SDK for
 * insecure TLS processing) to fall back to StrictHostKeyChecking=no. Doing so allows any host key,
 * including one presented by a man-in-the-middle attacker, and logs a warning each time it is used.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class UssCmd {

    private static final Logger LOG = LoggerFactory.getLogger(UssCmd.class);

    private final SshConnection connection;

    /**
     * UssCmd constructor
     *
     * @param connection SshConnection object
     */
    public UssCmd(final SshConnection connection) {
        ValidateUtils.checkSshConnection(connection);
        this.connection = connection;
    }

    /**
     * Creates and establishes an authenticated SSH session for reuse across
     * multiple USS command invocations.
     * <p>
     * The returned session can be used with
     * {@link #issueCommandBySession(ManagedSession, String, int)} and
     * {@link #issueCommandResponseBySession(ManagedSession, String, int)}
     * to avoid establishing and authenticating a new SSH connection for
     * each command.
     * <p>
     * The caller is responsible for closing the session when it is no longer
     * needed. Using try-with-resources is recommended to ensure proper
     * session cleanup.
     * <p>
     * SSH host key verification is enabled by default; see the class-level
     * Javadoc for configuration and security requirements.
     *
     * @param timeout int value in milliseconds used as the SSH session
     *                connection timeout
     * @return connected and authenticated SSH session
     * @throws UssCmdException if the SSH session connection fails or times out
     * @throws IllegalArgumentException if the timeout is not positive
     */
    public ManagedSession createSession(final int timeout) throws UssCmdException {
        if (timeout <= 0) {
            throw new IllegalArgumentException("timeout must be greater than zero");
        }

        try {
            return new ManagedSession(connection, timeout);
        } catch (JSchException e) {
            if (isSocketTimeout(e)) {
                final String errMsg = "SSH session connection timed out after " + timeout + " ms";
                throw new UssCmdException(errMsg, e);
            }

            throw new UssCmdException(e.getMessage(), e);
        }
    }

    /**
     * Executes one or more USS commands and returns the combined command output.
     * <p>
     * Standard error is redirected to standard output on the remote system before
     * execution. This allows output produced by multiple commands to be returned
     * as a single stream while preserving the practical ordering of standard output
     * and standard error messages.
     * <p>
     * The SSH host key of the target system must already be present in the current
     * user's default known_hosts file inside their home directory ({@code .ssh/known_hosts},
     * e.g., {@code ~/.ssh/known_hosts} on Unix or {@code %USERPROFILE%\.ssh\known_hosts} on Windows),
     * or this call fails with a JSchException wrapped in UssCmdException with a message like:
     * 'reject HostKey'. Host key verification is enabled by default; see the class-level Javadoc
     * for the "zowe.sdk.allow.insecure.connection" opt-out.
     *
     * @param command string value containing one or more USS commands
     * @param timeout int value in milliseconds used independently as the timeout for
     *                the SSH session connection, SSH channel connection, and remote
     *                command execution. The timeout is not a single cumulative timeout
     *                for the entire operation, so the total elapsed time may exceed the specified timeout.
     * @return combined standard output and standard error generated by the USS command
     * @throws UssCmdException if an SSH connection, channel connection, or command
     *                         execution fails or times out
     */
    public String issueCommand(final String command, final int timeout) throws UssCmdException {
        try (final ManagedSession session = createSession(timeout)) {
            return issueCommandBySession(session, command, timeout);
        }
    }

    /**
     * Executes one or more USS commands using an existing SSH session and
     * returns the combined command output.
     * <p>
     * Standard error is redirected to standard output on the remote system
     * before execution, preserving the practical ordering of output messages.
     * <p>
     * A new SSH execution channel is created and closed for each invocation.
     * The supplied SSH session is not closed by this method and must be
     * closed by the caller when no longer needed. Shell state is not preserved
     * between command invocations.
     * <p>
     * The supplied session determines the target system. Disconnected
     * sessions are not automatically reestablished.
     *
     * @param session connected SSH session created by {@link #createSession(int)}
     * @param command string value containing one or more USS commands
     * @param timeout int value in milliseconds used independently as the timeout
     *                for SSH channel connection and remote command execution.
     *                The total elapsed time may exceed the specified timeout.
     * @return combined standard output and standard error generated by the USS command
     * @throws UssCmdException if the SSH session is disconnected, channel connection
     *                         fails, or command execution fails or times out
     * @throws IllegalArgumentException if the session is null or timeout is not positive
     */
    public String issueCommandBySession(final ManagedSession session,
                                        final String command,
                                        final int timeout) throws UssCmdException {
        final String orderedCommand = "{ " + command.trim() + "\n} 2>&1; ";
        final UssCmdResponse ussCmdResponse = executeCommand(session, orderedCommand, timeout);
        return ussCmdResponse.getStdout();
    }

    /**
     * Executes one or more USS commands and returns a detailed response containing
     * standard output, standard error, and the remote command exit status.
     * <p>
     * Unlike {@link #issueCommand(String, int)}, standard output and standard error
     * are captured separately. Because they are transported as separate SSH streams,
     * their relative interleaving is not preserved in the returned response.
     * <p>
     * The SSH host key of the target system must already be present in the current
     * user's default known_hosts file inside their home directory ({@code .ssh/known_hosts},
     * e.g., {@code ~/.ssh/known_hosts} on Unix or {@code %USERPROFILE%\.ssh\known_hosts} on Windows),
     * or this call fails with a JSchException wrapped in UssCmdException with a message like:
     * 'reject HostKey'. Host key verification is enabled by default; see the class-level Javadoc
     * for the "zowe.sdk.allow.insecure.connection" opt-out.
     *
     * @param command string value containing one or more USS commands
     * @param timeout int value in milliseconds used independently as the timeout for
     *                the SSH session connection, SSH channel connection, and remote
     *                command execution. The timeout is not a single cumulative timeout
     *                for the entire operation, so the total elapsed time may exceed the specified timeout.
     * @return response containing standard output, standard error, and the remote command exit status
     * @throws UssCmdException if an SSH connection, channel connection, or command
     *                         execution fails or times out
     */
    public UssCmdResponse issueCommandResponse(final String command, final int timeout)
            throws UssCmdException {
        try (final ManagedSession session = createSession(timeout)) {
            return issueCommandResponseBySession(session, command, timeout);
        }
    }

    /**
     * Executes one or more USS commands using an existing SSH session and
     * returns a detailed response containing standard output, standard error,
     * and the remote command exit status.
     * <p>
     * Unlike {@link #issueCommandBySession(ManagedSession, String, int)},
     * standard output and standard error are captured separately. Because they
     * are transported as separate SSH streams, their relative interleaving
     * is not preserved in the returned response.
     * <p>
     * A new SSH execution channel is created and closed for each invocation.
     * The supplied SSH session is not closed by this method and must be
     * closed by the caller when no longer needed. Shell state is not preserved
     * between command invocations.
     * <p>
     * The supplied session determines the target system. Disconnected
     * sessions are not automatically reestablished.
     *
     * @param session connected SSH session created by {@link #createSession(int)}
     * @param command string value containing one or more USS commands
     * @param timeout int value in milliseconds used independently as the timeout
     *                for SSH channel connection and remote command execution.
     *                The total elapsed time may exceed the specified timeout.
     * @return response containing standard output, standard error, and the remote
     *         command exit status
     * @throws UssCmdException if the SSH session is disconnected, channel connection
     *                         fails, or command execution fails or times out
     * @throws IllegalArgumentException if the session is null or timeout is not positive
     */
    public UssCmdResponse issueCommandResponseBySession(final ManagedSession session,
                                                        final String command,
                                                        final int timeout) throws UssCmdException {
        return executeCommand(session, command, timeout);
    }

    /**
     * Executes the specified USS command over SSH and captures the command output,
     * error output, and exit status.
     * <p>
     * The supplied command is executed exactly as provided. Callers that require
     * stdout and stderr to be combined in remote execution order should apply the
     * appropriate shell redirection, such as {@code 2>&1}, before invoking this
     * method.
     * <p>
     * The timeout value is applied independently to the SSH channel
     * connection and remote command execution. Therefore, the total
     * elapsed time may exceed the specified timeout.
     *
     * @param session connected SSH session
     * @param command command string to execute on the remote USS system
     * @param timeout timeout value in milliseconds
     * @return response containing stdout, stderr, and the remote command exit status
     * @throws UssCmdException if the SSH connection, channel connection, or command
     *                         execution fails or times out
     */
    private UssCmdResponse executeCommand(final ManagedSession session,
                                          final String command,
                                          final int timeout)
            throws UssCmdException {

        if (session == null) {
            throw new IllegalArgumentException("session must not be null");
        }

        if (timeout <= 0) {
            throw new IllegalArgumentException("timeout must be greater than zero");
        }

        if (!session.isConnected()) {
            throw new UssCmdException("SSH session is not connected");
        }

        try (final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
             final ByteArrayOutputStream stderr = new ByteArrayOutputStream();
             final ManagedChannel channel =
                     new ManagedChannel(session.get(), command, stdout, stderr, timeout)) {

            final long startTime = System.nanoTime();
            final ChannelExec execChannel = channel.get();

            // Check isClosed() to detect normal process completion.
            while (!execChannel.isClosed()) {
                WaitUtil.wait(100);

                // Protect against network hangs or stuck processes.
                if ((System.nanoTime() - startTime)
                        > TimeUnit.MILLISECONDS.toNanos(timeout)) {

                    throw new UssCmdException(
                            "Command execution timed out after " + timeout + " ms",
                            new TimeoutException("SSH execution limit exceeded.")
                    );
                }
            }

            final int exitStatus = execChannel.getExitStatus();

            if (exitStatus == -1 && !session.isConnected()) {
                throw new UssCmdException(
                        "SSH session disconnected before command completion");
            }

            return new UssCmdResponse(
                    stdout.toString(),
                    stderr.toString(),
                    exitStatus
            );
        } catch (IOException | JSchException e) {
            if (isSocketTimeout(e)) {
                throw new UssCmdException(
                        "SSH operation timed out after " + timeout
                                + " ms. Consider increasing the timeout value if "
                                + "the operation requires more time to complete.",
                        e
                );
            }

            throw new UssCmdException(e.getMessage(), e);
        }
    }

    /**
     * Determines whether the specified throwable or any of its causes is a {@link SocketTimeoutException}.
     *
     * @param throwable throwable to inspect
     * @return true if the throwable or any of its causes is a {@link SocketTimeoutException}; false otherwise
     */
    private static boolean isSocketTimeout(final Throwable throwable) {
        Throwable cause = throwable;

        while (cause != null) {
            if (cause instanceof SocketTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }

        return false;
    }

    /**
     * AutoCloseable wrapper for JSch Session
     * <p>
     * Verifies the remote host's SSH key against the current user's default known_hosts file
     * ({@code ~/.ssh/known_hosts}) via StrictHostKeyChecking=yes, so an unknown or changed host key
     * (a possible man-in-the-middle) causes connect() to fail rather than being silently accepted.
     * Set the "zowe.sdk.allow.insecure.connection" system property to {@code true} to bypass this
     * check (StrictHostKeyChecking=no); doing so is logged as a warning.
     */
    public static final class ManagedSession implements AutoCloseable {

        private static final String DEFAULT_KNOWN_HOSTS_PATH =
                System.getProperty("user.home") + File.separator + ".ssh" + File.separator + "known_hosts";

        private final Session session;

        ManagedSession(final SshConnection connection, final int timeout) throws JSchException {
            final JSch jsch = new JSch();
            this.session = jsch.getSession(connection.getUser(), connection.getHost(), connection.getPort());
            session.setPassword(connection.getPassword());
            final Properties config = new Properties();
            config.put("PreferredAuthentications", "password");
            final boolean insecure = Boolean.parseBoolean(
                    System.getProperty(RestConstant.INSECURE_PROPERTY_NAME, "false"));
            if (insecure) {
                // Insecure mode
                LOG.warn("{} is enabled; SSH host key verification is disabled for this connection",
                        RestConstant.INSECURE_PROPERTY_NAME);
                config.put("StrictHostKeyChecking", "no");
            } else {
                // Secure mode
                jsch.setKnownHosts(DEFAULT_KNOWN_HOSTS_PATH);
                config.put("StrictHostKeyChecking", "yes");
            }
            session.setConfig(config);
            session.connect(timeout);
        }

        Session get() {
            return session;
        }

        /**
         * Determines whether the underlying SSH session is connected.
         * <p>
         * This method reports the current connection state and does not
         * actively verify remote system availability.
         *
         * @return true if the SSH session is connected; false otherwise
         */
        public boolean isConnected() {
            return session.isConnected();
        }

        /**
         * Disconnects the underlying SSH session if it is connected.
         * Once closed, the session can no longer be used to execute USS commands.
         */
        @Override
        public void close() {
            if (isConnected()) {
                session.disconnect();
            }
        }
    }

    /**
     * AutoCloseable wrapper for JSch ChannelExec
     */
    static class ManagedChannel implements AutoCloseable {
        private final ChannelExec channel;

        ManagedChannel(final Session session,
                       final String command,
                       final OutputStream responseStream,
                       final OutputStream errorStream,
                       final int timeout) throws JSchException {
            this.channel = (ChannelExec) session.openChannel("exec");

            try {
                channel.setCommand(command);
                channel.setOutputStream(responseStream);
                channel.setErrStream(errorStream);
                channel.connect(timeout);
            } catch (JSchException | RuntimeException e) {
                channel.disconnect();
                throw e;
            }
        }

        ChannelExec get() {
            return channel;
        }

        @Override
        public void close() {
            if (channel.isConnected()) {
                channel.disconnect();
            }
        }
    }

}
