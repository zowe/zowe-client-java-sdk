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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import zowe.client.sdk.core.SshConnection;
import zowe.client.sdk.zosuss.exception.UssCmdException;
import zowe.client.sdk.zosuss.response.UssCmdResponse;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Class containing unit tests for UssCmd.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class UssCmdTest {

    private SshConnection mockConnection;

    @BeforeEach
    public void setup() {
        mockConnection = mock(SshConnection.class);
        when(mockConnection.getUser()).thenReturn("testuser");
        when(mockConnection.getHost()).thenReturn("localhost");
        when(mockConnection.getPort()).thenReturn(22);
        when(mockConnection.getPassword()).thenReturn("testpass");
    }

    @Test
    public void tstIssueCommandReturnsOutputSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);

        when(mockChannel.isClosed()).thenReturn(false, true);
        when(mockChannel.isConnected()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> {
                                 final OutputStream stdout =
                                         (OutputStream) context.arguments().get(2);
                                 stdout.write("mock output".getBytes());
                                 when(mock.get()).thenReturn(mockChannel);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);
            final String result = cmd.issueCommand("echo test", 1000);

            assertEquals("mock output", result);

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandUsesOrderedOutputRedirectionSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        final AtomicReference<String> capturedCommand = new AtomicReference<>();

        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> {
                                 capturedCommand.set(
                                         (String) context.arguments().get(1));
                                 when(mock.get()).thenReturn(mockChannel);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);
            cmd.issueCommand("echo test", 1000);

            assertEquals(
                    "{ echo test\n} 2>&1; ",
                    capturedCommand.get()
            );

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandTrimsCommandBeforeWrappingSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        final AtomicReference<String> capturedCommand = new AtomicReference<>();

        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> {
                                 capturedCommand.set(
                                         (String) context.arguments().get(1));
                                 when(mock.get()).thenReturn(mockChannel);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);
            cmd.issueCommand(
                    "   cd test; touch frank; ls   ",
                    1000
            );

            assertEquals(
                    "{ cd test; touch frank; ls\n} 2>&1; ",
                    capturedCommand.get()
            );

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandResponseReturnsStdoutStderrAndExitCodeFailure() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);

        when(mockChannel.isClosed()).thenReturn(false, true);
        when(mockChannel.getExitStatus()).thenReturn(1);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> {
                                 final OutputStream stdout =
                                         (OutputStream) context.arguments().get(2);
                                 final OutputStream stderr =
                                         (OutputStream) context.arguments().get(3);

                                 stdout.write("standard output".getBytes());
                                 stderr.write("standard error".getBytes());

                                 when(mock.get()).thenReturn(mockChannel);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);

            final UssCmdResponse response =
                    cmd.issueCommandResponse("ls /invalid", 1000);

            assertEquals("standard output", response.getStdout());
            assertEquals("standard error", response.getStderr());
            assertEquals(1, response.getExitCode());
            assertFalse(response.isSuccess());

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandResponseReturnsSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);

        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> when(mock.get()).thenReturn(mockChannel))) {

            final UssCmd cmd = new UssCmd(mockConnection);

            final UssCmdResponse response =
                    cmd.issueCommandResponse("echo test", 1000);

            assertEquals("", response.getStdout());
            assertEquals("", response.getStderr());
            assertEquals(0, response.getExitCode());
            assertTrue(response.isSuccess());

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandResponseDoesNotModifyCommandSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        final AtomicReference<String> capturedCommand = new AtomicReference<>();

        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             });
             MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class,
                             (mock, context) -> {
                                 capturedCommand.set(
                                         (String) context.arguments().get(1));
                                 when(mock.get()).thenReturn(mockChannel);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);

            cmd.issueCommandResponse(
                    "cd test; touch frank; ls",
                    1000
            );

            assertEquals(
                    "cd test; touch frank; ls",
                    capturedCommand.get()
            );

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandThrowsExceptionOnZeroTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);

        assertThrows(
                IllegalArgumentException.class,
                () -> cmd.issueCommand("echo test", 0)
        );
    }

    @Test
    public void tstIssueCommandThrowsExceptionOnNegativeTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);

        assertThrows(
                IllegalArgumentException.class,
                () -> cmd.issueCommand("echo test", -1)
        );
    }

    @Test
    public void tstIssueCommandResponseThrowsExceptionOnZeroTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);

        assertThrows(
                IllegalArgumentException.class,
                () -> cmd.issueCommandResponse("echo test", 0)
        );
    }

    @Test
    public void tstIssueCommandResponseThrowsExceptionOnNegativeTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);

        assertThrows(
                IllegalArgumentException.class,
                () -> cmd.issueCommandResponse("echo test", -1)
        );
    }

    @Test
    public void tstIssueCommandThrowsExceptionOnJSchErrorFailure() throws Exception {
        final Session mockSession = mock(Session.class);

        when(mockSession.openChannel("exec"))
                .thenThrow(new JSchException("SSH error"));

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(
                             UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);

            final UssCmdException exception = assertThrows(
                    UssCmdException.class,
                    () -> cmd.issueCommand("bad cmd", 1000)
            );

            assertEquals("SSH error", exception.getMessage());

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
        }
    }

    @Test
    public void tstIssueCommandResponseThrowsExceptionOnJSchErrorFailure() throws Exception {
        final Session mockSession = mock(Session.class);

        when(mockSession.openChannel("exec"))
                .thenThrow(new JSchException("SSH error"));

        try (MockedConstruction<UssCmd.ManagedSession> mockedSessions =
                     Mockito.mockConstruction(
                             UssCmd.ManagedSession.class,
                             (mock, context) -> {
                                 when(mock.get()).thenReturn(mockSession);
                                 when(mock.isConnected()).thenReturn(true);
                             })) {

            final UssCmd cmd = new UssCmd(mockConnection);

            final UssCmdException exception = assertThrows(
                    UssCmdException.class,
                    () -> cmd.issueCommandResponse("bad cmd", 1000)
            );

            assertEquals("SSH error", exception.getMessage());

            assertEquals(1, mockedSessions.constructed().size());
            Mockito.verify(mockedSessions.constructed().get(0)).close();
        }
    }

    @Test
    public void tstCreateSessionSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        try (MockedConstruction<JSch> mockedJsch = Mockito.mockConstruction(JSch.class,
                (mock, context) -> when(mock.getSession("testuser", "localhost", 22))
                        .thenReturn(mockSession))) {
            final UssCmd cmd = new UssCmd(mockConnection);
            when(mockSession.isConnected()).thenReturn(true);
            try (final UssCmd.ManagedSession session = cmd.createSession(1000)) {
                assertTrue(session.isConnected());
                assertEquals(1, mockedJsch.constructed().size());
                Mockito.verify(mockSession).connect(1000);
                Mockito.verify(mockSession, Mockito.never()).disconnect();
            }
            Mockito.verify(mockSession).disconnect();
        }
    }

    @Test
    public void tstCreateSessionZeroTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        assertThrows(IllegalArgumentException.class, () -> cmd.createSession(0));
    }

    @Test
    public void tstCreateSessionNegativeTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        assertThrows(IllegalArgumentException.class, () -> cmd.createSession(-1));
    }

    @Test
    public void tstCreateSessionJSchErrorFailure() throws Exception {
        final Session mockSession = mock(Session.class);
        final JSchException cause = new JSchException("SSH error");
        Mockito.doThrow(cause).when(mockSession).connect(1000);
        try (MockedConstruction<JSch> ignored = Mockito.mockConstruction(JSch.class,
                (mock, context) -> when(mock.getSession("testuser", "localhost", 22))
                        .thenReturn(mockSession))) {
            final UssCmd cmd = new UssCmd(mockConnection);
            final UssCmdException exception = assertThrows(UssCmdException.class,
                    () -> cmd.createSession(1000));
            assertEquals("SSH error", exception.getMessage());
            assertSame(cause, exception.getCause());
        }
    }

    @Test
    public void tstCreateSessionTimeoutFailure() throws Exception {
        final Session mockSession = mock(Session.class);
        final JSchException cause = new JSchException("SSH error", new SocketTimeoutException());
        Mockito.doThrow(cause).when(mockSession).connect(1000);
        try (MockedConstruction<JSch> ignored = Mockito.mockConstruction(JSch.class,
                (mock, context) -> when(mock.getSession("testuser", "localhost", 22))
                        .thenReturn(mockSession))) {
            final UssCmd cmd = new UssCmd(mockConnection);
            final UssCmdException exception = assertThrows(UssCmdException.class,
                    () -> cmd.createSession(1000));
            assertEquals("SSH session connection timed out after 1000 ms", exception.getMessage());
            assertSame(cause, exception.getCause());
        }
    }

    @Test
    public void tstIssueCommandBySessionReturnsOutputSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        when(session.get()).thenReturn(mockSession);
        when(session.isConnected()).thenReturn(true);
        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(0);
        try (MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class, (mock, context) -> {
                         assertSame(mockSession, context.arguments().get(0));
                         assertEquals("{ echo test\n} 2>&1; ", context.arguments().get(1));
                         ((OutputStream) context.arguments().get(2)).write("mock output".getBytes());
                         when(mock.get()).thenReturn(mockChannel);
                     })) {
            final UssCmd cmd = new UssCmd(mockConnection);
            assertEquals("mock output", cmd.issueCommandBySession(session, " echo test ", 1000));
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
            Mockito.verify(session, Mockito.never()).close();
        }
    }

    @Test
    public void tstIssueCommandResponseBySessionReturnsStdoutStderrAndExitCodeFailure() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        when(session.get()).thenReturn(mockSession);
        when(session.isConnected()).thenReturn(true);
        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(1);
        try (MockedConstruction<UssCmd.ManagedChannel> mockedChannels =
                     Mockito.mockConstruction(UssCmd.ManagedChannel.class, (mock, context) -> {
                         assertSame(mockSession, context.arguments().get(0));
                         assertEquals("ls /invalid", context.arguments().get(1));
                         ((OutputStream) context.arguments().get(2)).write("standard output".getBytes());
                         ((OutputStream) context.arguments().get(3)).write("standard error".getBytes());
                         when(mock.get()).thenReturn(mockChannel);
                     })) {
            final UssCmd cmd = new UssCmd(mockConnection);
            final UssCmdResponse response = cmd.issueCommandResponseBySession(session, "ls /invalid", 1000);
            assertEquals("standard output", response.getStdout());
            assertEquals("standard error", response.getStderr());
            assertEquals(1, response.getExitCode());
            assertFalse(response.isSuccess());
            assertEquals(1, mockedChannels.constructed().size());
            Mockito.verify(mockedChannels.constructed().get(0)).close();
            Mockito.verify(session, Mockito.never()).close();
        }
    }

    @Test
    public void tstIssueCommandBySessionReuseSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec firstChannel = mock(ChannelExec.class);
        final ChannelExec secondChannel = mock(ChannelExec.class);
        when(mockSession.isConnected()).thenReturn(true);
        when(mockSession.openChannel("exec")).thenReturn(firstChannel, secondChannel);
        for (final ChannelExec channel : new ChannelExec[]{firstChannel, secondChannel}) {
            when(channel.isClosed()).thenReturn(true);
            when(channel.isConnected()).thenReturn(true);
            when(channel.getExitStatus()).thenReturn(0);
        }
        try (MockedConstruction<JSch> mockedJsch = Mockito.mockConstruction(JSch.class,
                (mock, context) -> when(mock.getSession("testuser", "localhost", 22))
                        .thenReturn(mockSession))) {
            final UssCmd cmd = new UssCmd(mockConnection);
            try (final UssCmd.ManagedSession session = cmd.createSession(1000)) {
                assertEquals("", cmd.issueCommandBySession(session, "pwd", 1000));
                assertTrue(cmd.issueCommandResponseBySession(session, "ls", 1000).isSuccess());
                assertEquals(1, mockedJsch.constructed().size());
                Mockito.verify(mockSession).connect(1000);
                Mockito.verify(mockSession, Mockito.times(2)).openChannel("exec");
                Mockito.verify(firstChannel).connect(1000);
                Mockito.verify(secondChannel).connect(1000);
                Mockito.verify(firstChannel).disconnect();
                Mockito.verify(secondChannel).disconnect();
                Mockito.verify(mockSession, Mockito.never()).disconnect();
            }
            Mockito.verify(mockSession).disconnect();
        }
    }

    @Test
    public void tstIssueCommandBySessionNullSessionFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        assertThrows(IllegalArgumentException.class,
                () -> cmd.issueCommandBySession(null, "pwd", 1000));
    }

    @Test
    public void tstIssueCommandResponseBySessionNullSessionFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        assertThrows(IllegalArgumentException.class,
                () -> cmd.issueCommandResponseBySession(null, "pwd", 1000));
    }

    @Test
    public void tstIssueCommandBySessionZeroTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        assertThrows(IllegalArgumentException.class,
                () -> cmd.issueCommandBySession(session, "pwd", 0));
    }

    @Test
    public void tstIssueCommandResponseBySessionNegativeTimeoutFailure() {
        final UssCmd cmd = new UssCmd(mockConnection);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        assertThrows(IllegalArgumentException.class,
                () -> cmd.issueCommandResponseBySession(session, "pwd", -1));
    }

    @Test
    public void tstIssueCommandBySessionDisconnectedFailure() throws Exception {
        final UssCmd cmd = new UssCmd(mockConnection);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        when(session.isConnected()).thenReturn(false);
        final UssCmdException exception = assertThrows(UssCmdException.class,
                () -> cmd.issueCommandBySession(session, "pwd", 1000));
        assertEquals("SSH session is not connected", exception.getMessage());
        Mockito.verify(session, Mockito.never()).get();
        Mockito.verify(session, Mockito.never()).close();
    }

    @Test
    public void tstIssueCommandBySessionConnectionLostFailure() throws Exception {
        final UssCmd cmd = new UssCmd(mockConnection);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        when(session.isConnected()).thenReturn(true, false);
        when(session.get()).thenReturn(mockSession);
        when(mockSession.openChannel("exec")).thenReturn(mockChannel);
        when(mockChannel.isClosed()).thenReturn(true);
        when(mockChannel.getExitStatus()).thenReturn(-1);
        final UssCmdException exception = assertThrows(UssCmdException.class,
                () -> cmd.issueCommandBySession(session, "pwd", 1000));
        assertTrue(exception.getMessage().contains("SSH session disconnected"));
        Mockito.verify(session, Mockito.never()).close();
    }

    @Test
    public void tstIssueCommandBySessionTimeoutFailure() throws Exception {
        final UssCmd cmd = new UssCmd(mockConnection);
        final UssCmd.ManagedSession session = mock(UssCmd.ManagedSession.class);
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        when(session.isConnected()).thenReturn(true);
        when(session.get()).thenReturn(mockSession);
        when(mockSession.openChannel("exec")).thenReturn(mockChannel);
        when(mockChannel.isClosed()).thenReturn(false);
        when(mockChannel.isConnected()).thenReturn(true);
        final UssCmdException exception = assertThrows(UssCmdException.class,
                () -> cmd.issueCommandBySession(session, "pwd", 1));
        assertEquals("Command execution timed out after 1 ms", exception.getMessage());
        Mockito.verify(mockChannel).disconnect();
        Mockito.verify(session, Mockito.never()).close();
    }

    @Test
    public void tstManagedSessionCloseSuccess() throws Exception {
        final Session mockSession = mock(Session.class);
        when(mockSession.isConnected()).thenReturn(true, false, false);
        try (MockedConstruction<JSch> ignored = Mockito.mockConstruction(JSch.class,
                (mock, context) -> when(mock.getSession("testuser", "localhost", 22))
                        .thenReturn(mockSession))) {
            final UssCmd.ManagedSession session = new UssCmd(mockConnection).createSession(1000);
            session.close();
            assertFalse(session.isConnected());
            session.close();
            Mockito.verify(mockSession).disconnect();
        }
    }

    @Test
    public void tstManagedChannelConnectionFailure() throws Exception {
        final Session mockSession = mock(Session.class);
        final ChannelExec mockChannel = mock(ChannelExec.class);
        when(mockSession.openChannel("exec")).thenReturn(mockChannel);
        final JSchException cause = new JSchException("Channel connection failed");
        Mockito.doThrow(cause).when(mockChannel).connect(1000);
        try (final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
             final ByteArrayOutputStream stderr = new ByteArrayOutputStream()) {
            final JSchException exception = assertThrows(JSchException.class,
                    () -> new UssCmd.ManagedChannel(mockSession, "pwd", stdout, stderr, 1000));
            assertSame(cause, exception);
            Mockito.verify(mockChannel).disconnect();
            Mockito.verify(mockSession, Mockito.never()).disconnect();
        }
    }

}
