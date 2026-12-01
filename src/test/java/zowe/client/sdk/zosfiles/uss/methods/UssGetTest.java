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
import kong.unirest.core.Headers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.core.ZosConnectionFactory;
import zowe.client.sdk.rest.*;
import zowe.client.sdk.rest.exception.ZosmfRequestException;
import zowe.client.sdk.rest.type.ZosmfRequestType;
import zowe.client.sdk.zosfiles.uss.input.UssGetInputData;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.withSettings;

/**
 * Class containing unit tests for UssGet.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class UssGetTest {

    private final ZosConnection connection = ZosConnectionFactory
            .createBasicConnection("1", 443, "1", "1");
    private final ZosConnection tokenConnection = ZosConnectionFactory
            .createTokenConnection("1", 443, new Cookie("hello=hello"));
    private GetTextZosmfRequest mockTextGetRequest;
    private GetTextZosmfRequest mockTextGetRequestToken;
    private UssGet ussGet;

    @BeforeEach
    public void init() throws ZosmfRequestException {
        mockTextGetRequest = Mockito.mock(GetTextZosmfRequest.class);
        Mockito.when(mockTextGetRequest.executeRequest()).thenReturn(
                new Response("text", 200, "success"));
        doCallRealMethod().when(mockTextGetRequest).setUrl(any());
        doCallRealMethod().when(mockTextGetRequest).getUrl();

        mockTextGetRequestToken = Mockito.mock(GetTextZosmfRequest.class,
                withSettings().useConstructor(tokenConnection));
        Mockito.when(mockTextGetRequestToken.executeRequest()).thenReturn(
                new Response("text", 200, "success"));
        doCallRealMethod().when(mockTextGetRequestToken).setHeaders(anyMap());
        doCallRealMethod().when(mockTextGetRequestToken).setStandardHeaders();
        doCallRealMethod().when(mockTextGetRequestToken).setUrl(any());
        doCallRealMethod().when(mockTextGetRequestToken).getHeaders();
        doCallRealMethod().when(mockTextGetRequestToken).getUrl();

        ussGet = new UssGet(connection);
    }

    @Test
    public void tstUssGetTextFileTargetPathSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final String response = ussGet.getText("/xxx/xx");
        assertEquals("text", response);
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx", mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetTextFileTargetPathToggleTokenSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequestToken);
        String response = ussGet.getText("/xxx/xx");
        assertEquals(Map.of(
                "X-IBM-Data-Type", "text",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "text/plain; charset=UTF-8"
        ), mockTextGetRequestToken.getHeaders());
        assertEquals("text", response);
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx", mockTextGetRequestToken.getUrl());
    }

    @Test
    public void tstUssGetTextFileTargetPathDefaultResponseSuccess() throws ZosmfRequestException {
        final GetTextZosmfRequest mockTextGetRequest = Mockito.mock(GetTextZosmfRequest.class);
        Mockito.when(mockTextGetRequest.executeRequest()).thenReturn(
                new Response(null, 200, "success"));
        doCallRealMethod().when(mockTextGetRequest).setUrl(any());
        doCallRealMethod().when(mockTextGetRequest).getUrl();
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final String response = ussGet.getText("/xxx/xx");
        assertEquals("", response);
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx", mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetBinaryFileTargetPathSuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final byte[] data = "data".getBytes();
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(
                new Response(data, 200, "success"));
        doCallRealMethod().when(mockStreamGetRequest).setUrl(any());
        doCallRealMethod().when(mockStreamGetRequest).getUrl();
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        final byte[] response = ussGet.getBinary("/xxx/xx");
        assertArrayEquals(data, response);
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx", mockStreamGetRequest.getUrl());
    }

    @Test
    public void tstUssGetBinaryFileTargetPathDefaultResponseSuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final byte[] data = new byte[0];
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(
                new Response(data, 200, "success"));
        doCallRealMethod().when(mockStreamGetRequest).setUrl(any());
        doCallRealMethod().when(mockStreamGetRequest).getUrl();
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        final byte[] response = ussGet.getBinary("/xxx/xx");
        assertArrayEquals(data, response);
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx", mockStreamGetRequest.getUrl());
    }

    @Test
    public void tstUssGetTextFileInvalidPathFailure() throws ZosmfRequestException {
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> ussGet.getText("name"));
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssGetTextFileNullTargetPathFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getText(null));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetTextFileEmptyTargetPathFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getText(""));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetTextFileEmptyTargetPathWithSpacesFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getText("  "));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetBinaryFileNullTargetPathFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getBinary(null));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetBinaryFileInvalidTargetPathFailure() throws ZosmfRequestException {
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> ussGet.getBinary("name"));
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssGetBinaryFileEmptyTargetPathFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getBinary(""));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetBinaryFileEmptyTargetPathWithSpacesFailure() throws ZosmfRequestException {
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ussGet.getBinary("   "));
        assertEquals("fileNamePath is either null or empty", exception.getMessage());
    }

    @Test
    public void tstUssGetCommonNullParamsFailure() throws ZosmfRequestException {
        final NullPointerException exception = assertThrows(NullPointerException.class,
                () -> ussGet.getCommon("/xxx/xx/x", null));
        assertEquals("getInputData is null", exception.getMessage());
    }

    @Test
    public void tstUssGetCommonInvalidTargetPathWithParamsFailure() throws ZosmfRequestException {
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> ussGet.getCommon("name", new UssGetInputData.Builder().build()));
        assertEquals("specify valid path value", exception.getMessage());
    }

    @Test
    public void tstUssGetNullConnectionFailure() {
        final NullPointerException exception = assertThrows(NullPointerException.class,
                () -> new UssGet(null));
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstUssGetSecondaryConstructorWithValidTextRequestTypeSuccess() {
        ZosConnection connection = Mockito.mock(ZosConnection.class);
        ZosmfRequest request = Mockito.mock(GetTextZosmfRequest.class);
        UssGet ussGet = new UssGet(connection, request);
        assertNotNull(ussGet);
    }

    @Test
    public void tstUssGetSecondaryConstructorWithValidStreamRequestTypeSuccess() {
        ZosConnection connection = Mockito.mock(ZosConnection.class);
        ZosmfRequest request = Mockito.mock(GetStreamZosmfRequest.class);
        UssGet ussGet = new UssGet(connection, request);
        assertNotNull(ussGet);
    }

    @Test
    public void tstUssGetSecondaryConstructorWithNullRequestFailure() {
        ZosConnection connection = Mockito.mock(ZosConnection.class);
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new UssGet(connection, null)
        );
        assertEquals("request is null", exception.getMessage());
    }

    @Test
    public void tstGetEtagBeforeGetSuccess() {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        assertNull(ussGet.getEtag());
    }

    @Test
    public void tstUssGetTextWithEtagSuccess() throws ZosmfRequestException {
        Mockito.when(mockTextGetRequest.executeRequest()).thenReturn(responseWithEtag("text", "\"12345\""));
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        assertEquals("text", ussGet.getText("/xxx/xx"));
        assertEquals("\"12345\"", ussGet.getEtag());
    }

    @Test
    public void tstUssGetBinaryWithEtagSuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final byte[] data = "data".getBytes();
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(responseWithEtag(data, "\"12345\""));
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        assertArrayEquals(data, ussGet.getBinary("/xxx/xx"));
        assertEquals("\"12345\"", ussGet.getEtag());
    }

    @Test
    public void tstUssGetCommonWithEtagSuccess() throws ZosmfRequestException {
        final Response expected = responseWithEtag("text", "\"12345\"");
        Mockito.when(mockTextGetRequest.executeRequest()).thenReturn(expected);
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final Response response = ussGet.getCommon("/xxx/xx", new UssGetInputData.Builder().build());
        assertSame(expected, response);
        assertEquals("\"12345\"", response.getHeader("ETag").orElseThrow());
        assertEquals("\"12345\"", ussGet.getEtag());
    }

    @Test
    public void tstUssGetWithoutEtagSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        assertEquals("text", ussGet.getText("/xxx/xx"));
        assertNull(ussGet.getEtag());
    }

    @Test
    public void tstUssGetWithMultipleEtagValuesSuccess() throws ZosmfRequestException {
        Mockito.when(mockTextGetRequest.executeRequest())
                .thenReturn(responseWithEtag("text", "\"12345\""), responseWithEtag("second", "\"67890\""));
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        ussGet.getText("/xxx/xx");
        assertEquals("\"12345\"", ussGet.getEtag());
        assertEquals("second", ussGet.getText("/xxx/other"));
        assertEquals("\"67890\"", ussGet.getEtag());
    }

    @Test
    public void tstUssGetEtagResetOnMissingHeaderSuccess() throws ZosmfRequestException {
        Mockito.when(mockTextGetRequest.executeRequest())
                .thenReturn(responseWithEtag("text", "\"12345\""),
                        new Response("second", 200, "success", null, new Headers()));
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        ussGet.getText("/xxx/xx");
        assertEquals("\"12345\"", ussGet.getEtag());
        assertEquals("second", ussGet.getText("/xxx/other"));
        assertNull(ussGet.getEtag());
    }

    @Test
    public void tstUssGetEtagResetOnRequestFailureSuccess() throws ZosmfRequestException {
        final ZosmfRequestException expected = new ZosmfRequestException("request failed");
        Mockito.when(mockTextGetRequest.executeRequest())
                .thenReturn(responseWithEtag("text", "\"12345\"")).thenThrow(expected);
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        ussGet.getText("/xxx/xx");
        assertEquals("\"12345\"", ussGet.getEtag());
        assertSame(expected, assertThrows(ZosmfRequestException.class,
                () -> ussGet.getText("/xxx/other")));
        assertNull(ussGet.getEtag());
    }

    @Test
    public void tstUssGetEtagResetOnInvalidPathFailure() throws ZosmfRequestException {
        Mockito.when(mockTextGetRequest.executeRequest()).thenReturn(responseWithEtag("text", "\"12345\""));
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        ussGet.getText("/xxx/xx");
        assertEquals("\"12345\"", ussGet.getEtag());
        assertThrows(IllegalStateException.class, () -> ussGet.getText("name"));
        assertNull(ussGet.getEtag());
        Mockito.verify(mockTextGetRequest, Mockito.times(1)).executeRequest();
    }

    @Test
    public void tstUssGetCommonWithSearchSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().search("hello").build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?search=hello",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithResearchSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().research("a.*b").build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?research=a.*b",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithInsensitiveFalseSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().search("hello").insensitive(false).build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?search=hello&insensitive=false",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithMaxReturnSizeSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().search("hello").maxreturnsize(10).build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?search=hello&maxreturnsize=10",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithMultipleQueryParamsSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().search("hello").insensitive(false).maxreturnsize(10).build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?search=hello&insensitive=false&maxreturnsize=10",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithEncodedSearchSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().search("a b+c&d").build();
        final Response response = ussGet.getCommon("/xxx/xx", inputData);
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("https://1:443/zosmf/restfiles/fs%2Fxxx%2Fxx?search=a%20b%2Bc%26d",
                mockTextGetRequest.getUrl());
    }

    @Test
    public void tstUssGetCommonWithRecordsRangeSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final UssGetInputData inputData = new UssGetInputData.Builder().recordsRange("0-10").build();
        ussGet.getCommon("/xxx/xx", inputData);
        Mockito.verify(mockTextGetRequest).setHeaders(Map.of(
                "X-IBM-Data-Type", "text", "X-IBM-Record-Range", "0-10"));
    }

    @Test
    public void tstUssGetCommonWithBinarySuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final byte[] data = "data".getBytes();
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(new Response(data, 200, "success"));
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        final Response response = ussGet.getCommon("/xxx/xx", new UssGetInputData.Builder().binary(true).build());
        assertArrayEquals(data, response.getResponsePhraseAsBytes().orElseThrow());
        Mockito.verify(mockStreamGetRequest).setHeaders(Map.of("X-IBM-Data-Type", "binary"));
    }

    @Test
    public void tstUssGetCommonWithTextSuccess() throws ZosmfRequestException {
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        final Response response = ussGet.getCommon("/xxx/xx", new UssGetInputData.Builder().build());
        assertEquals("text", response.getResponsePhraseAsString().orElseThrow());
        Mockito.verify(mockTextGetRequest).setHeaders(Map.of("X-IBM-Data-Type", "text"));
    }

    @Test
    public void tstUssGetBinaryFileNullResponseSuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(new Response(null, 200, "success"));
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        assertArrayEquals(new byte[0], ussGet.getBinary("/xxx/xx"));
    }

    @Test
    public void tstUssGetTextWithRequestExceptionFailure() throws ZosmfRequestException {
        final ZosmfRequestException expected = new ZosmfRequestException("request failed");
        Mockito.when(mockTextGetRequest.executeRequest()).thenThrow(expected);
        final UssGet ussGet = new UssGet(connection, mockTextGetRequest);
        assertSame(expected, assertThrows(ZosmfRequestException.class,
                () -> ussGet.getText("/xxx/xx")));
    }

    @Test
    public void tstUssGetBinaryWithRequestExceptionFailure() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final ZosmfRequestException expected = new ZosmfRequestException("request failed");
        Mockito.when(mockStreamGetRequest.executeRequest()).thenThrow(expected);
        final UssGet ussGet = new UssGet(connection, mockStreamGetRequest);
        assertSame(expected, assertThrows(ZosmfRequestException.class,
                () -> ussGet.getBinary("/xxx/xx")));
    }

    @Test
    public void tstUssGetSecondaryConstructorWithNullConnectionFailure() {
        final NullPointerException exception = assertThrows(NullPointerException.class,
                () -> new UssGet(null, mockTextGetRequest));
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstUssGetRequestTypeSwitchSuccess() throws ZosmfRequestException {
        final GetStreamZosmfRequest mockStreamGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        final byte[] data = "data".getBytes();
        Mockito.when(mockStreamGetRequest.executeRequest()).thenReturn(new Response(data, 200, "success"));
        try (MockedStatic<ZosmfRequestFactory> factory = Mockito.mockStatic(ZosmfRequestFactory.class)) {
            factory.when(() -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_TEXT))
                    .thenReturn(mockTextGetRequest);
            factory.when(() -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_STREAM))
                    .thenReturn(mockStreamGetRequest);

            final UssGet ussGet = new UssGet(connection);
            assertEquals("text", ussGet.getText("/xxx/xx"));
            assertArrayEquals(data, ussGet.getBinary("/xxx/xx"));
            assertEquals("text", ussGet.getText("/xxx/xx"));

            factory.verify(() -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_TEXT),
                    Mockito.times(2));
            factory.verify(() -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_STREAM));
            Mockito.verify(mockTextGetRequest, Mockito.times(2)).executeRequest();
            Mockito.verify(mockStreamGetRequest).executeRequest();
        }
    }

    private static Response responseWithEtag(final Object body, final String etag) {
        final Headers headers = new Headers();
        headers.add("ETag", etag);
        return new Response(body, 200, "success", null, headers);
    }

}
