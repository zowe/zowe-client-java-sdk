/*
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License v2.0 which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Copyright Contributors to the Zowe Project.
 */
package zowe.client.sdk.zosfiles.uss.methods;

import kong.unirest.core.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.core.ZosConnectionFactory;
import zowe.client.sdk.rest.PutStreamZosmfRequest;
import zowe.client.sdk.rest.PutTextZosmfRequest;
import zowe.client.sdk.rest.Response;
import zowe.client.sdk.rest.ZosmfRequest;
import zowe.client.sdk.rest.ZosmfRequestFactory;
import zowe.client.sdk.rest.exception.ZosmfRequestException;
import zowe.client.sdk.rest.type.ZosmfRequestType;
import zowe.client.sdk.zosfiles.uss.input.UssWriteInputData;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.withSettings;

/**
 * Class containing unit tests for UssWrite.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class UssWriteTest {

    private final ZosConnection connection = ZosConnectionFactory
            .createBasicConnection("1", 443, "1", "1");
    private final ZosConnection tokenConnection = ZosConnectionFactory
            .createTokenConnection("1", 443, new Cookie("hello=hello"));
    private PutTextZosmfRequest mockTextPutRequest;
    private PutTextZosmfRequest mockTextPutRequestToken;
    private UssWrite ussWrite;

    @BeforeEach
    public void init() throws ZosmfRequestException {
        mockTextPutRequest = Mockito.mock(PutTextZosmfRequest.class);
        Mockito.when(mockTextPutRequest.executeRequest()).thenReturn(
                new Response("{}", 200, "success"));
        doCallRealMethod().when(mockTextPutRequest).setUrl(any());
        doCallRealMethod().when(mockTextPutRequest).getUrl();

        mockTextPutRequestToken = Mockito.mock(PutTextZosmfRequest.class,
                withSettings().useConstructor(tokenConnection));
        Mockito.when(mockTextPutRequestToken.executeRequest()).thenReturn(
                new Response("{}", 200, "success"));
        doCallRealMethod().when(mockTextPutRequestToken).setHeaders(anyMap());
        doCallRealMethod().when(mockTextPutRequestToken).setStandardHeaders();
        doCallRealMethod().when(mockTextPutRequestToken).setUrl(any());
        doCallRealMethod().when(mockTextPutRequestToken).getHeaders();
        doCallRealMethod().when(mockTextPutRequestToken).getUrl();

        ussWrite = new UssWrite(connection);
    }

    @Test
    public void tstUssWriteTextSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        final Response response = ussWrite.writeText("/xx/xx/x", "text");
        assertEquals("{}", response.getResponsePhrase().orElse("n\\a").toString());
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("success", response.getStatusText().orElse("n\\a"));
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxx%2Fxx%2Fx",
                mockTextPutRequest.getUrl());
    }

    @Test
    public void tstUssWriteTextToggleTokenSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(tokenConnection, mockTextPutRequestToken);
        final Response response = ussWrite.writeText("/xx/xx/x", "text");
        assertEquals(Map.of(
                "X-IBM-Data-Type", "text;",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
        assertEquals("{}", response.getResponsePhrase().orElse("n\\a").toString());
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("success", response.getStatusText().orElse("n\\a"));
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxx%2Fxx%2Fx",
                mockTextPutRequestToken.getUrl());
    }

    @Test
    public void tstUssWriteBinarySuccess() throws ZosmfRequestException {
        final PutStreamZosmfRequest mockStreamPutRequest =
                Mockito.mock(PutStreamZosmfRequest.class);
        Mockito.when(mockStreamPutRequest.executeRequest()).thenReturn(
                new Response(new byte[0], 200, "success"));
        doCallRealMethod().when(mockStreamPutRequest).setUrl(any());
        doCallRealMethod().when(mockStreamPutRequest).getUrl();

        final UssWrite ussWrite = new UssWrite(connection, mockStreamPutRequest);
        final Response response = ussWrite.writeBinary("/xx/xx/x", new byte[0]);

        assertArrayEquals(new byte[0],
                (byte[]) response.getResponsePhrase().orElseThrow());
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("success", response.getStatusText().orElse("n\\a"));
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxx%2Fxx%2Fx",
                mockStreamPutRequest.getUrl());
    }

    @Test
    public void tstUssWriteTextNullTargetPathFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeText(null, "content")
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteTextEmptyTargetPathFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeText("", "content")
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteTextEmptyTargetPathWithSpacesFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeText("    ", "content")
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteTextInvalidTargetPathFailure() {
        final IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> ussWrite.writeText("name", "text")
        );
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssWriteBinaryNullTargetPathFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeBinary(null, new byte[0])
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteBinaryEmptyTargetPathFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeBinary("", new byte[0])
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteBinaryEmptyTargetPathWithSpacesFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeBinary("   ", new byte[0])
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteBinaryInvalidTargetPathFailure() {
        final IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> ussWrite.writeBinary("name", new byte[0])
        );
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssWriteCommonNullTargetPathWithParamsFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeCommon(null,
                        new UssWriteInputData.Builder().build())
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteCommonEmptyTargetPathWithParamsFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeCommon("",
                        new UssWriteInputData.Builder().build())
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteCommonEmptyTargetPathWithSpacesWithParamsFailure() {
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.writeCommon("  ",
                        new UssWriteInputData.Builder().build())
        );
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssWriteCommonNullParamsFailure() {
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> ussWrite.writeCommon("/xx/xx/x", null)
        );
        assertEquals("writeInputData is null", exception.getMessage());
    }

    @Test
    public void tstUssWriteCommonInvalidTargetPathFailure() {
        final IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> ussWrite.writeCommon("name",
                        new UssWriteInputData.Builder().build())
        );
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssWriteNullConnectionFailure() {
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new UssWrite(null)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstUssWriteSecondaryConstructorWithValidRequestTypeSuccess() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final ZosmfRequest request = Mockito.mock(PutTextZosmfRequest.class);
        final UssWrite ussWrite = new UssWrite(connection, request);
        assertNotNull(ussWrite);
    }

    @Test
    public void tstUssWriteSecondaryConstructorWithNullConnectionFailure() {
        final ZosmfRequest request = Mockito.mock(PutTextZosmfRequest.class);
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new UssWrite(null, request)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstUssWriteSecondaryConstructorWithNullRequestFailure() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new UssWrite(connection, null)
        );
        assertEquals("request is null", exception.getMessage());
    }

    @Test
    public void tstUssWriteWithoutEtagSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);

        final Response response = ussWrite.writeText("/xx/xx/x", "text");

        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(
                Map.of("X-IBM-Data-Type", "text;"));
    }

    @Test
    public void tstUssWriteTextWithEtagSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        final Response response = ussWrite.writeText("/xx/xx/x", "text");

        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxx%2Fxx%2Fx",
                mockTextPutRequest.getUrl());
        Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "text;",
                "If-Match", "\"123456\""
        ));
        Mockito.verify(mockTextPutRequest).setBody("text");
    }

    @Test
    public void tstUssWriteBinaryWithEtagSuccess() throws ZosmfRequestException {
        final PutStreamZosmfRequest mockStreamPutRequest =
                Mockito.mock(PutStreamZosmfRequest.class);
        Mockito.when(mockStreamPutRequest.executeRequest()).thenReturn(
                new Response(new byte[0], 200, "success"));

        final byte[] content = {1, 2, 3};
        final UssWrite ussWrite = new UssWrite(connection, mockStreamPutRequest);
        ussWrite.setEtag("\"123456\"");

        final Response response = ussWrite.writeBinary("/xx/xx/x", content);

        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockStreamPutRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "binary;",
                "If-Match", "\"123456\""
        ));
        Mockito.verify(mockStreamPutRequest).setBody(content);
    }

    @Test
    public void tstUssWriteCommonWithEtagSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        final UssWriteInputData writeInputData = new UssWriteInputData.Builder()
                .textContent("text")
                .build();

        final Response response = ussWrite.writeCommon("/xx/xx/x", writeInputData);

        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "text;",
                "If-Match", "\"123456\""
        ));
    }

    @Test
    public void tstUssWriteTokenWithEtagSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(tokenConnection, mockTextPutRequestToken);
        ussWrite.setEtag("\"123456\"");

        final Response response = ussWrite.writeText("/xx/xx/x", "text");

        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals(Map.of(
                "X-IBM-Data-Type", "text;",
                "If-Match", "\"123456\"",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
    }

    @Test
    public void tstUssWriteWithMultipleEtagValuesSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(tokenConnection, mockTextPutRequestToken);

        ussWrite.setEtag("\"123456\"");
        ussWrite.writeText("/xx/xx/x", "text1");

        assertEquals("\"123456\"",
                mockTextPutRequestToken.getHeaders().get("If-Match"));

        ussWrite.setEtag("\"654321\"");
        ussWrite.writeText("/xx/xx/x", "text2");

        assertEquals("\"654321\"",
                mockTextPutRequestToken.getHeaders().get("If-Match"));
    }

    @Test
    public void tstUssWriteEtagResetSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(tokenConnection, mockTextPutRequestToken);

        ussWrite.setEtag("\"123456\"");
        ussWrite.writeText("/xx/xx/x", "text1");

        assertEquals("\"123456\"",
                mockTextPutRequestToken.getHeaders().get("If-Match"));

        ussWrite.writeText("/xx/xx/x", "text2");

        assertFalse(mockTextPutRequestToken.getHeaders().containsKey("If-Match"));
        assertEquals(Map.of(
                "X-IBM-Data-Type", "text;",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
    }

    @Test
    public void tstUssWriteEtagResetOnRequestFailureSuccess()
            throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(tokenConnection, mockTextPutRequestToken);

        Mockito.when(mockTextPutRequestToken.executeRequest())
                .thenThrow(new ZosmfRequestException("request failed"))
                .thenReturn(new Response("{}", 200, "success"));

        ussWrite.setEtag("\"123456\"");

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> ussWrite.writeText("/xx/xx/x", "text1")
        );

        assertEquals("request failed", exception.getMessage());
        assertEquals("\"123456\"",
                mockTextPutRequestToken.getHeaders().get("If-Match"));

        final Response response = ussWrite.writeText("/xx/xx/x", "text2");

        assertEquals(200, response.getStatusCode().orElse(-1));
        assertFalse(mockTextPutRequestToken.getHeaders().containsKey("If-Match"));
    }

    @Test
    public void tstUssWritePreconditionFailedWithEtagHintFailure() throws ZosmfRequestException {
        final Response failResponse = new Response("", 412, "precondition failed");
        Mockito.when(mockTextPutRequest.executeRequest())
                .thenThrow(new ZosmfRequestException("http status error code: 412", failResponse));
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> ussWrite.writeText("/xx/xx/x", "text")
        );

        assertEquals("http status error code: 412, status text: precondition failed - " +
                        "the supplied etag does not match the current file; re-fetch the etag and retry",
                exception.getMessage());
        assertSame(failResponse, exception.getResponse());
        assertNotNull(exception.getCause());
    }

    @Test
    public void tstUssWritePreconditionFailedWithoutEtagNoHintFailure() throws ZosmfRequestException {
        final Response failResponse = new Response("", 412, "precondition failed");
        Mockito.when(mockTextPutRequest.executeRequest())
                .thenThrow(new ZosmfRequestException("http status error code: 412", failResponse));
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> ussWrite.writeText("/xx/xx/x", "text")
        );

        assertEquals("http status error code: 412", exception.getMessage());
    }

    @Test
    public void tstUssWriteOtherStatusWithEtagNoHintFailure() throws ZosmfRequestException {
        final Response failResponse = new Response("", 500, "internal server error");
        Mockito.when(mockTextPutRequest.executeRequest())
                .thenThrow(new ZosmfRequestException("http status error code: 500", failResponse));
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> ussWrite.writeText("/xx/xx/x", "text")
        );

        assertEquals("http status error code: 500", exception.getMessage());
    }

    @Test
    public void tstUssWriteEtagWithRequestTypeSwitchSuccess()
            throws ZosmfRequestException {
        final PutStreamZosmfRequest mockStreamPutRequest =
                Mockito.mock(PutStreamZosmfRequest.class);
        Mockito.when(mockStreamPutRequest.executeRequest()).thenReturn(
                new Response(new byte[0], 200, "success"));

        try (MockedStatic<ZosmfRequestFactory> mocked =
                     Mockito.mockStatic(ZosmfRequestFactory.class)) {

            mocked.when(() -> ZosmfRequestFactory.buildRequest(
                            connection, ZosmfRequestType.PUT_TEXT))
                    .thenReturn(mockTextPutRequest);

            mocked.when(() -> ZosmfRequestFactory.buildRequest(
                            connection, ZosmfRequestType.PUT_STREAM))
                    .thenReturn(mockStreamPutRequest);

            final UssWrite ussWrite = new UssWrite(connection);

            ussWrite.setEtag("\"123456\"");
            ussWrite.writeText("/xx/xx/x", "text");

            Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                    "X-IBM-Data-Type", "text;",
                    "If-Match", "\"123456\""
            ));

            ussWrite.setEtag("\"654321\"");
            ussWrite.writeBinary("/xx/xx/x", new byte[]{1, 2, 3});

            Mockito.verify(mockStreamPutRequest).setHeaders(Map.of(
                    "X-IBM-Data-Type", "binary;",
                    "If-Match", "\"654321\""
            ));

            ussWrite.writeText("/xx/xx/x", "text2");

            Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                    "X-IBM-Data-Type", "text;"
            ));

            mocked.verify(() -> ZosmfRequestFactory.buildRequest(
                    connection, ZosmfRequestType.PUT_TEXT), Mockito.times(2));

            mocked.verify(() -> ZosmfRequestFactory.buildRequest(
                    connection, ZosmfRequestType.PUT_STREAM));
        }
    }

    @Test
    public void tstUssWriteEtagWithFileEncodingAndCrlfSuccess()
            throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        final UssWriteInputData writeInputData =
                Mockito.mock(UssWriteInputData.class);

        Mockito.when(writeInputData.isBinary()).thenReturn(false);
        Mockito.when(writeInputData.isCrlf()).thenReturn(true);
        Mockito.when(writeInputData.getTextContent()).thenReturn(
                java.util.Optional.of("text"));

        // Supply the encoding value using the actual builder API.
        final UssWriteInputData encodingInputData =
                new UssWriteInputData.Builder()
                        .fileEncoding("IBM-1047")
                        .build();

        Mockito.when(writeInputData.getFileEncoding())
                .thenReturn(encodingInputData.getFileEncoding());

        final Response response = ussWrite.writeCommon("/xx/xx/x", writeInputData);

        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "text;fileEncoding=IBM-1047;crlf=true;",
                "If-Match", "\"123456\""
        ));
    }

    @Test
    public void tstUssWriteEtagRetainedOnValidationFailureSuccess()
            throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);
        ussWrite.setEtag("\"123456\"");

        assertThrows(IllegalArgumentException.class,
                () -> ussWrite.writeText("", "text"));

        Mockito.verify(mockTextPutRequest, Mockito.never()).executeRequest();

        final Response response = ussWrite.writeText("/xx/xx/x", "text");

        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "text;",
                "If-Match", "\"123456\""
        ));
    }

    @Test
    public void tstSetEtagWithNullValueSuccess() throws ZosmfRequestException {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);

        ussWrite.setEtag("\"123456\"");
        ussWrite.setEtag(null);
        ussWrite.writeText("/xx/xx/x", "text");

        Mockito.verify(mockTextPutRequest).setHeaders(
                Map.of("X-IBM-Data-Type", "text;"));
    }

    @Test
    public void tstSetEtagWithEmptyValueFailure() {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);

        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.setEtag("")
        );

        assertEquals("etag is either null or empty", exception.getMessage());
    }

    @Test
    public void tstSetEtagWithBlankValueFailure() {
        final UssWrite ussWrite = new UssWrite(connection, mockTextPutRequest);

        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ussWrite.setEtag(" ")
        );

        assertEquals("etag is either null or empty", exception.getMessage());
    }

}
