/*
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License v2.0 which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Copyright Contributors to the Zowe Project.
 */
package zowe.client.sdk.zosfiles.dsn.methods;

import kong.unirest.core.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.core.ZosConnectionFactory;
import zowe.client.sdk.rest.PutTextZosmfRequest;
import zowe.client.sdk.rest.Response;
import zowe.client.sdk.rest.ZosmfRequest;
import zowe.client.sdk.rest.exception.ZosmfRequestException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.withSettings;

/**
 * Class containing unit tests for DsnWrite.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class DsnWriteTest {

    private final ZosConnection connection = ZosConnectionFactory
            .createBasicConnection("1", 443, "1", "1");
    private final ZosConnection tokenConnection = ZosConnectionFactory
            .createTokenConnection("1", 443, new Cookie("hello=hello"));
    private PutTextZosmfRequest mockTextPutRequest;
    private PutTextZosmfRequest mockTextPutRequestToken;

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
    }

    @Test
    public void tstDsnWriteDatasetSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final Response response = dsnWrite.write("TEXT_PDS", "data");
        assertEquals("{}", response.getResponsePhrase().orElse("n\\a").toString());
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("success", response.getStatusText().orElse("n\\a"));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEXT_PDS",
                mockTextPutRequest.getUrl());
    }

    @Test
    public void tstDsnWriteMemberTokenSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(tokenConnection, mockTextPutRequestToken);
        final Response response = dsnWrite.write("TEXT_PDS", "MEMBER", "data");
        assertEquals(Map.of(
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
        assertEquals("{}", response.getResponsePhrase().orElse("n\\a").toString());
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("success", response.getStatusText().orElse("n\\a"));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEXT_PDS(MEMBER)",
                mockTextPutRequestToken.getUrl());
    }

    @Test
    public void tstDsnWriteSecondaryConstructorWithValidRequestTypeSuccess() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final ZosmfRequest request = Mockito.mock(PutTextZosmfRequest.class);
        final DsnWrite dsnWrite = new DsnWrite(connection, request);
        assertNotNull(dsnWrite);
    }

    @Test
    public void tstDsnWriteSecondaryConstructorWithNullConnectionFailure() {
        final ZosmfRequest request = Mockito.mock(PutTextZosmfRequest.class);
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnWrite(null, request)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstDsnWriteSecondaryConstructorWithNullRequestFailure() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnWrite(connection, null)
        );
        assertEquals("request is null", exception.getMessage());
    }

    @Test
    public void tstDsnWriteSecondaryConstructorWithInvalidRequestTypeFailure() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final ZosmfRequest request = Mockito.mock(ZosmfRequest.class);
        final IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new DsnWrite(connection, request)
        );
        assertEquals("PUT_TEXT request type required", exception.getMessage());
    }

    @Test
    public void tstDsnWritePrimaryConstructorWithValidConnectionSuccess() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final DsnWrite dsnWrite = new DsnWrite(connection);
        assertNotNull(dsnWrite);
    }

    @Test
    public void tstDsnWritePrimaryConstructorWithNullConnectionFailure() {
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnWrite(null)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstDsnWriteNullContentFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> dsnWrite.write("TEXT_PDS", null)
        );
        assertEquals("content is null", exception.getMessage());
    }

    @Test
    public void tstDsnWriteNullDatasetNameFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.write(null, "data")
        );
        assertEquals("datasetName is either null or empty", exception.getMessage());
    }

    @Test
    public void tstDsnWriteBlankDatasetNameFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.write(" ", "data")
        );
        assertEquals("datasetName is either null or empty", exception.getMessage());
    }

    @Test
    public void tstDsnWriteNullMemberNameFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.write("TEXT_PDS", null, "data")
        );
        assertEquals("memberName is either null or empty", exception.getMessage());
    }

    @Test
    public void tstDsnWriteBlankMemberNameFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.write("TEXT_PDS", " ", "data")
        );
        assertEquals("memberName is either null or empty", exception.getMessage());
    }

    @Test
    public void tstDsnWriteEmptyContentSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final Response response = dsnWrite.write("TEXT_PDS", "");
        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setBody("");
    }

    @Test
    public void tstDsnWriteWithoutEtagSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final Response response = dsnWrite.write("TEXT_PDS", "data");
        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(Map.of());
    }

    @Test
    public void tstDsnWritePreconditionFailedWithEtagHintFailure() throws ZosmfRequestException {
        final Response failResponse = new Response("", 412, "precondition failed");
        Mockito.when(mockTextPutRequest.executeRequest())
                .thenThrow(new ZosmfRequestException("http status error code: 412", failResponse));
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        dsnWrite.setEtag("\"123456\"");

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> dsnWrite.write("TEXT_PDS", "data")
        );

        assertEquals("http status error code: 412, status text: precondition failed - " +
                        "the supplied etag does not match the current file; re-fetch the etag and retry",
                exception.getMessage());
        assertSame(failResponse, exception.getResponse());
    }

    @Test
    public void tstDsnWritePreconditionFailedWithoutEtagNoHintFailure() throws ZosmfRequestException {
        final Response failResponse = new Response("", 412, "precondition failed");
        Mockito.when(mockTextPutRequest.executeRequest())
                .thenThrow(new ZosmfRequestException("http status error code: 412", failResponse));
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);

        final ZosmfRequestException exception = assertThrows(
                ZosmfRequestException.class,
                () -> dsnWrite.write("TEXT_PDS", "data")
        );

        assertEquals("http status error code: 412", exception.getMessage());
    }

    @Test
    public void tstDsnWriteWithEtagSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        dsnWrite.setEtag("\"123456\"");
        final Response response = dsnWrite.write("TEXT_PDS", "data");
        assertEquals(200, response.getStatusCode().orElse(-1));
        Mockito.verify(mockTextPutRequest).setHeaders(
                Map.of("If-Match", "\"123456\""));
    }

    @Test
    public void tstDsnWriteMemberWithEtagSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        dsnWrite.setEtag("\"123456\"");
        final Response response = dsnWrite.write("TEXT_PDS", "MEMBER", "data");
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEXT_PDS(MEMBER)",
                mockTextPutRequest.getUrl());
        Mockito.verify(mockTextPutRequest).setHeaders(
                Map.of("If-Match", "\"123456\""));
    }

    @Test
    public void tstDsnWriteTokenWithEtagSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(tokenConnection, mockTextPutRequestToken);
        dsnWrite.setEtag("\"123456\"");
        final Response response = dsnWrite.write("TEXT_PDS", "data");
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertEquals(Map.of(
                "If-Match", "\"123456\"",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
    }

    @Test
    public void tstDsnWriteWithMultipleEtagValuesSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(tokenConnection, mockTextPutRequestToken);

        dsnWrite.setEtag("\"123456\"");
        dsnWrite.write("TEXT_PDS", "data1");
        assertEquals("\"123456\"", mockTextPutRequestToken.getHeaders().get("If-Match"));

        dsnWrite.setEtag("\"654321\"");
        dsnWrite.write("TEXT_PDS", "data2");
        assertEquals("\"654321\"", mockTextPutRequestToken.getHeaders().get("If-Match"));
    }

    @Test
    public void tstDsnWriteEtagResetSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(tokenConnection, mockTextPutRequestToken);

        dsnWrite.setEtag("\"123456\"");
        dsnWrite.write("TEXT_PDS", "data1");
        assertEquals("\"123456\"", mockTextPutRequestToken.getHeaders().get("If-Match"));

        dsnWrite.write("TEXT_PDS", "data2");
        assertFalse(mockTextPutRequestToken.getHeaders().containsKey("If-Match"));
        assertEquals(Map.of(
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextPutRequestToken.getHeaders());
    }

    @Test
    public void tstDsnWriteEtagResetOnRequestFailureSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(tokenConnection, mockTextPutRequestToken);

        Mockito.when(mockTextPutRequestToken.executeRequest())
                .thenThrow(new ZosmfRequestException("request failed"))
                .thenReturn(new Response("{}", 200, "success"));

        dsnWrite.setEtag("\"123456\"");

        assertThrows(ZosmfRequestException.class,
                () -> dsnWrite.write("TEXT_PDS", "data1"));

        assertEquals("\"123456\"", mockTextPutRequestToken.getHeaders().get("If-Match"));

        final Response response = dsnWrite.write("TEXT_PDS", "data2");
        assertEquals(200, response.getStatusCode().orElse(-1));
        assertFalse(mockTextPutRequestToken.getHeaders().containsKey("If-Match"));
    }

    @Test
    public void tstSetEtagWithNullValueSuccess() throws ZosmfRequestException {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);

        dsnWrite.setEtag("\"123456\"");
        dsnWrite.setEtag(null);
        dsnWrite.write("TEXT_PDS", "data");

        Mockito.verify(mockTextPutRequest).setHeaders(Map.of());
    }

    @Test
    public void tstSetEtagWithEmptyValueFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.setEtag("")
        );
        assertEquals("etag is either null or empty", exception.getMessage());
    }

    @Test
    public void tstSetEtagWithBlankValueFailure() {
        final DsnWrite dsnWrite = new DsnWrite(connection, mockTextPutRequest);
        final IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dsnWrite.setEtag(" ")
        );
        assertEquals("etag is either null or empty", exception.getMessage());
    }

}
