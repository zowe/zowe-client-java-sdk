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

import org.junit.jupiter.api.Test;
import zowe.client.sdk.rest.Response;
import zowe.client.sdk.rest.exception.ZosmfRequestException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Class containing unit tests for EtagUtils.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class EtagUtilsTest {

    @Test
    public void tstToEtagExceptionPreconditionFailedWithEtagSuccess() {
        final Response response = new Response("", 412, "precondition failed");
        final ZosmfRequestException original = new ZosmfRequestException("original", response);

        final ZosmfRequestException result = EtagUtils.toEtagException(original, "\"123456\"");

        assertNotSame(original, result);
        assertEquals("http status error code: 412, status text: precondition failed - " +
                "the supplied etag does not match the current file; re-fetch the etag and retry", result.getMessage());
        assertSame(response, result.getResponse());
        assertSame(original, result.getCause());
    }

    @Test
    public void tstToEtagExceptionPreconditionFailedWithoutEtagSuccess() {
        final Response response = new Response("", 412, "precondition failed");
        final ZosmfRequestException original = new ZosmfRequestException("original", response);

        assertSame(original, EtagUtils.toEtagException(original, null));
    }

    @Test
    public void tstToEtagExceptionOtherStatusWithEtagSuccess() {
        final Response response = new Response("", 500, "internal server error");
        final ZosmfRequestException original = new ZosmfRequestException("original", response);

        assertSame(original, EtagUtils.toEtagException(original, "\"123456\""));
    }

    @Test
    public void tstToEtagExceptionNullResponseWithEtagSuccess() {
        final ZosmfRequestException original = new ZosmfRequestException("original");

        assertSame(original, EtagUtils.toEtagException(original, "\"123456\""));
    }

}
