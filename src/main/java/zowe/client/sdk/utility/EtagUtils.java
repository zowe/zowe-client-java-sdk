/*
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License v2.0 which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Copyright Contributors to the Zowe Project.
 */
package zowe.client.sdk.utility;

import zowe.client.sdk.rest.Response;
import zowe.client.sdk.rest.exception.ZosmfRequestException;

/**
 * Utility class for ETag (If-Match) related static helper methods.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public final class EtagUtils {

    private static final int HTTP_PRECONDITION_FAILED = 412;

    /**
     * Private constructor defined to avoid instantiation of class
     */
    private EtagUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Return the exception that should be thrown for a failed write request.
     * <p>
     * When an ETag was sent with the request and the failure is an HTTP 412 (precondition failed),
     * a new exception with a message explaining the ETag mismatch is returned. It retains the original
     * Response object and the original exception as its cause. Otherwise, the given exception is returned unchanged.
     *
     * @param e        exception thrown by the write request
     * @param sentEtag ETag value sent with the request, or null if none was sent
     * @return exception to throw
     */
    public static ZosmfRequestException toEtagException(final ZosmfRequestException e, final String sentEtag) {
        final Response response = e.getResponse();
        final int statusCode = response == null ? 0 : response.getStatusCode().orElse(0);
        if (sentEtag == null || statusCode != HTTP_PRECONDITION_FAILED) {
            return e;
        }
        final String errMsg = "http status error code: " + HTTP_PRECONDITION_FAILED + ", status text: " +
                response.getStatusText().orElse("precondition failed") +
                " - the supplied etag does not match the current file; re-fetch the etag and retry";
        return new ZosmfRequestException(errMsg, response, e);
    }

}
