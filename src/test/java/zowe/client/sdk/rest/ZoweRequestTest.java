/*
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License v2.0 which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Copyright Contributors to the Zowe Project.
 */
package zowe.client.sdk.rest;

import kong.unirest.core.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.core.ZosConnectionFactory;
import zowe.client.sdk.rest.exception.ZosmfRequestException;
import zowe.client.sdk.rest.type.ZosmfRequestType;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Class containing unit tests for ZoweRequest.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class ZoweRequestTest {

    private HttpResponse<JsonNode> mockReply;
    private ZosConnection connection;

    @SuppressWarnings("unchecked")
    @BeforeEach
    public void init() {
        mockReply = Mockito.mock(HttpResponse.class);
        connection = ZosConnectionFactory.createBasicConnection("1", 443, "1", "1");
    }

    @Test
    public void tstZoweRequestBuildResponseWithNullPhraseFailure() {
        Mockito.when(mockReply.getStatusText()).thenReturn("error");
        Mockito.when(mockReply.getStatus()).thenReturn(300);
        Mockito.when(mockReply.getBody()).thenReturn(null);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        String errMsg = "";
        try {
            request.buildResponse(mockReply);
        } catch (ZosmfRequestException e) {
            errMsg = e.getMessage();
        }
        final String expectedErrMsg = "http status error code: 300, status text: error, response phrase: ";
        assertEquals(expectedErrMsg, errMsg);
    }

    @Test
    public void tstZoweRequestBuildResponseWithEmptyJsonPhraseFailure() {
        Mockito.when(mockReply.getStatusText()).thenReturn("error");
        Mockito.when(mockReply.getStatus()).thenReturn(300);
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode(""));

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        String errMsg = "";
        try {
            request.buildResponse(mockReply);
        } catch (ZosmfRequestException e) {
            errMsg = e.getMessage();
        }
        final String expectedErrMsg = "http status error code: 300, status text: error, response phrase: {}";
        assertEquals(expectedErrMsg, errMsg);
    }

    @Test
    public void tstZoweRequestBuildResponseWithStatusTextAndPhraseSameValueFailure() {
        Mockito.when(mockReply.getStatusText()).thenReturn("{\"error\":\"error\"}");
        Mockito.when(mockReply.getStatus()).thenReturn(600);
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{\"error\":\"error\"}"));

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        String errMsg = "";
        try {
            request.buildResponse(mockReply);
        } catch (ZosmfRequestException e) {
            errMsg = e.getMessage();
        }
        assertEquals("http status error code: 600, status text: " + "{\"error\":\"error\"}", errMsg);
    }

    @Test
    public void tstZoweRequestBuildResponseWithEmptyStatusTextFailure() {
        Mockito.when(mockReply.getStatusText()).thenReturn("");
        Mockito.when(mockReply.getStatus()).thenReturn(600);
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{}"));

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        String errMsg = "";
        try {
            request.buildResponse(mockReply);
        } catch (ZosmfRequestException e) {
            errMsg = e.getMessage();
        }
        final String expectedErrMsg = "http status error code: 600, status text: n\\a, response phrase: {}";
        assertEquals(expectedErrMsg, errMsg);
    }

    @Test
    public void tstZoweRequestBuildResponseWithNullStatusTextFailure() {
        Mockito.when(mockReply.getStatusText()).thenReturn(null);
        Mockito.when(mockReply.getStatus()).thenReturn(600);
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{}"));

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        String errMsg = "";
        try {
            request.buildResponse(mockReply);
        } catch (ZosmfRequestException e) {
            errMsg = e.getMessage();
        }
        final String expectedErrMsg = "http status error code: 600, status text: n\\a, response phrase: {}";
        assertEquals(expectedErrMsg, errMsg);
    }

    @Test
    public void tstZoweRequestInitializeSslSetupFailure() {
        final ZosConnection connection = ZosConnectionFactory.createSslConnection("host", 443,
                "/file/file1", "dummy");
        final String errMsgWindows = "kong.unirest.core.UnirestConfigException: " +
                "java.io.FileNotFoundException: \\file\\file1 (The system cannot find the path specified)";
        final String errMsgMacOS = "kong.unirest.core.UnirestConfigException: " +
                "java.io.FileNotFoundException: /file/file1 (No such file or directory)";
        try {
            ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        } catch (Exception e) {
            assertTrue(e.getMessage().contains(errMsgWindows) || e.getMessage().contains(errMsgMacOS));
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupCertPasswordFailure() {
        final ZosConnection connection = ZosConnectionFactory.createSslConnection("host", 443,
                "src/test/resources/certs/badssl.com-client.p12", "dummy");
        final String errMsg = "java.io.IOException: keystore password was incorrect";
        try {
            ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        } catch (Exception e) {
            assertEquals(errMsg, e.getMessage());
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupCertPasswordSuccess() {
        final ZosConnection connection = ZosConnectionFactory.createSslConnection("host", 443,
                "src/test/resources/certs/badssl.com-client.p12", "badssl.com");
        try {
            ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        } catch (Exception e) {
            fail();
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupInsecureCertPasswordSuccess() {
        System.setProperty(RestConstant.INSECURE_PROPERTY_NAME, "true");
        try {
            final ZosConnection connection = ZosConnectionFactory.createSslConnection("hostInsecure", 443,
                    "src/test/resources/certs/badssl.com-client.p12", "badssl.com");
            ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        } catch (Exception e) {
            fail(e);
        } finally {
            System.clearProperty(RestConstant.INSECURE_PROPERTY_NAME);
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupInsecureCertPasswordFailure() {
        System.setProperty(RestConstant.INSECURE_PROPERTY_NAME, "true");
        try {
            final ZosConnection connection = ZosConnectionFactory.createSslConnection("hostInsecureFail", 443,
                    "src/test/resources/certs/badssl.com-client.p12", "dummy");
            final String errMsg = "keystore password was incorrect";
            try {
                ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
            } catch (Exception e) {
                assertTrue(e.getMessage().contains(errMsg));
            }
        } finally {
            System.clearProperty(RestConstant.INSECURE_PROPERTY_NAME);
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupCustomTrustStoreSuccess() {
        System.setProperty(RestConstant.TRUSTSTORE_PATH_PROPERTY_NAME, "src/test/resources/certs/badssl.com-client.p12");
        System.setProperty(RestConstant.TRUSTSTORE_PASSWORD_PROPERTY_NAME, "badssl.com");
        try {
            final ZosConnection connection = ZosConnectionFactory.createSslConnection("hostTrustStore", 443,
                    "src/test/resources/certs/badssl.com-client.p12", "badssl.com");
            ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        } catch (Exception e) {
            fail(e);
        } finally {
            System.clearProperty(RestConstant.TRUSTSTORE_PATH_PROPERTY_NAME);
            System.clearProperty(RestConstant.TRUSTSTORE_PASSWORD_PROPERTY_NAME);
        }
    }

    @Test
    public void tstZoweRequestInitializeSslSetupCustomTrustStoreFailure() {
        System.setProperty(RestConstant.TRUSTSTORE_PATH_PROPERTY_NAME, "src/test/resources/certs/badssl.com-client.p12");
        System.setProperty(RestConstant.TRUSTSTORE_PASSWORD_PROPERTY_NAME, "wrongpassword");
        try {
            final ZosConnection connection = ZosConnectionFactory.createSslConnection("hostTrustStoreFail", 443,
                    "src/test/resources/certs/badssl.com-client.p12", "badssl.com");
            final String errMsg = "keystore password was incorrect";
            try {
                ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
            } catch (Exception e) {
                assertTrue(e.getMessage().contains(errMsg));
            }
        } finally {
            System.clearProperty(RestConstant.TRUSTSTORE_PATH_PROPERTY_NAME);
            System.clearProperty(RestConstant.TRUSTSTORE_PASSWORD_PROPERTY_NAME);
        }
    }

    @Test
    public void tstZoweRequestInitializeBasicSetupSuccess() {
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("host", 443, "user", "password");
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        assertNotNull(request.getHeaders().get("Authorization"));
    }

    @Test
    public void tstZoweRequestInitializeTokenSetupSuccess() {
        final ZosConnection connection = ZosConnectionFactory
                .createTokenConnection("host", 443, new Cookie("hello", "world"));
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        assertNull(request.getHeaders().get("Authorization"));
    }

    @Test
    public void tstZoweRequestUsesDefaultTimeoutsSuccess() {
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("defaultTimeouts", 443, "user", "password");
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

        assertEquals(10_000, request.unirest.config().getConnectionTimeout());
        assertNull(request.unirest.config().getRequestTimeout());
    }

    @Test
    public void tstZoweRequestUsesConfiguredTimeoutsSuccess() {
        System.setProperty(RestConstant.CONNECT_TIMEOUT_PROPERTY_NAME, "30000");
        System.setProperty(RestConstant.REQUEST_TIMEOUT_PROPERTY_NAME, "120000");
        try {
            final ZosConnection connection = ZosConnectionFactory
                    .createBasicConnection("configuredTimeouts", 443, "user", "password");
            final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);

            assertEquals(30_000, request.unirest.config().getConnectionTimeout());
            assertEquals(120_000, request.unirest.config().getRequestTimeout());
        } finally {
            System.clearProperty(RestConstant.CONNECT_TIMEOUT_PROPERTY_NAME);
            System.clearProperty(RestConstant.REQUEST_TIMEOUT_PROPERTY_NAME);
        }
    }

    @Test
    public void tstZoweRequestRejectsInvalidTimeoutsFailure() {
        System.setProperty(RestConstant.CONNECT_TIMEOUT_PROPERTY_NAME, "not-a-number");
        try {
            final ZosConnection connection = ZosConnectionFactory
                    .createBasicConnection("invalidConnectTimeout", 443, "user", "password");
            final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON));
            assertTrue(exception.getMessage().contains(RestConstant.CONNECT_TIMEOUT_PROPERTY_NAME));
        } finally {
            System.clearProperty(RestConstant.CONNECT_TIMEOUT_PROPERTY_NAME);
        }

        System.setProperty(RestConstant.REQUEST_TIMEOUT_PROPERTY_NAME, "0");
        try {
            final ZosConnection connection = ZosConnectionFactory
                    .createBasicConnection("invalidRequestTimeout", 443, "user", "password");
            final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON));
            assertTrue(exception.getMessage().contains(RestConstant.REQUEST_TIMEOUT_PROPERTY_NAME));
        } finally {
            System.clearProperty(RestConstant.REQUEST_TIMEOUT_PROPERTY_NAME);
        }
    }

    @Test
    public void tstUrlConstructionWithBasePathSuccess() {
        // Create a connection with a base path
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("test.host", 443, "user", "password", "/custom/base/path");

        // Create a mock request to verify URL
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_JSON);

        // Set URL for a hypothetical endpoint
        final String RESOURCE_PATH = "/resource/endpoint";
        request.setUrl(connection.getZosmfUrl() + RESOURCE_PATH);

        // Verify the constructed URL contains the base path
        final String expectedUrl = "https://test.host:443/custom/base/path/zosmf/resource/endpoint";
        assertEquals(expectedUrl, request.getUrl());
    }

    @Test
    public void tstUrlConstructionWithoutBasePathSuccess() {
        // Create a connection without setting a base path
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("test.host", 443, "user", "password");

        // Create a mock request to verify URL
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_JSON);

        // Set URL for a hypothetical endpoint
        final String RESOURCE_PATH = "/resource/endpoint";
        request.setUrl(connection.getZosmfUrl() + RESOURCE_PATH);

        // Verify the constructed URL does not contain a base path
        final String expectedUrl = "https://test.host:443/zosmf/resource/endpoint";
        assertEquals(expectedUrl, request.getUrl());
    }

    @Test
    public void tstUrlConstructionWithInvalidHostNameFailure() {
        // Create a connection and set an empty base path
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("test.host:123foo", 443, "user", "password");
        // Create a mock request to verify URL
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_JSON);

        assertThrows(IllegalArgumentException.class, () -> request.setUrl(connection.getZosmfUrl()));
    }

    @Test
    public void tstUrlConstructionWithInvalidBasePathFailure() {
        // Create a connection and set an invalid base path
        final ZosConnection connection = ZosConnectionFactory
                .createBasicConnection("test.host", 443, "user", "password", "/test^/");
        // Create a mock request to verify URL
        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.GET_JSON);

        assertThrows(IllegalArgumentException.class, () -> request.setUrl(connection.getZosmfUrl()));
    }

    @Test
    public void tstBuildResponseThrowsOnHttpErrorFailure() {
        // Create a minimal concrete ZosmfRequest
        final ZosmfRequest request = new ZosmfRequest(connection) {
            @Override
            public Response executeRequest() {
                return null; // not used in this test
            }

            @Override
            public void setBody(Object body) {
            }

            @Override
            public void setStandardHeaders() {
            }
        };

        // Mock HttpResponse to simulate 404 error
        @SuppressWarnings("unchecked")
        HttpResponse<String> httpResponse = Mockito.mock(HttpResponse.class);
        Mockito.when(httpResponse.getStatus()).thenReturn(404);
        Mockito.when(httpResponse.getStatusText()).thenReturn("Not Found");
        Mockito.when(httpResponse.getBody()).thenReturn("Error occurred");
        Mockito.when(httpResponse.getCookies()).thenReturn(null);

        // Assert that buildResponse throws ZosmfRequestException
        ZosmfRequestException thrown = assertThrows(
                ZosmfRequestException.class,
                () -> request.buildResponse(httpResponse),
                "Expected buildResponse() to throw ZosmfRequestException"
        );

        // Verify correct message content
        assertTrue(thrown.getMessage().contains("http status error code: 404"));
        assertTrue(thrown.getMessage().contains("Not Found"));
    }

    @Test
    public void tstBuildResponseWithCookiesAndHeadersSuccess() throws ZosmfRequestException {
        final Cookies cookies = Mockito.mock(Cookies.class);
        final Headers headers = new Headers();
        headers.add("ETag", "\"12345\"");
        Mockito.when(mockReply.getStatus()).thenReturn(200);
        Mockito.when(mockReply.getStatusText()).thenReturn("OK");
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{\"name\":\"test\"}"));
        Mockito.when(mockReply.getCookies()).thenReturn(cookies);
        Mockito.when(mockReply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(mockReply);

        assertSame(cookies, response.getTokens());
        assertSame(headers, response.getHeaders());
        assertEquals("\"12345\"", response.getHeader("etag").orElseThrow());
        assertEquals("{\"name\":\"test\"}", response.getResponsePhraseAsString().orElseThrow());
    }

    @Test
    public void tstBuildResponseWithJsonArrayAndHeadersSuccess() throws ZosmfRequestException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"array\"");
        Mockito.when(mockReply.getStatus()).thenReturn(200);
        Mockito.when(mockReply.getStatusText()).thenReturn("OK");
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("[1,2]"));
        Mockito.when(mockReply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(mockReply);

        assertSame(headers, response.getHeaders());
        assertNull(response.getTokens());
        assertEquals("[1,2]", response.getResponsePhraseAsString().orElseThrow());
    }

    @Test
    public void tstBuildResponseWithStringAndHeadersSuccess() throws ZosmfRequestException {
        @SuppressWarnings("unchecked") final HttpResponse<String> reply = Mockito.mock(HttpResponse.class);
        final Headers headers = new Headers();
        headers.add("ETag", "\"text\"");
        Mockito.when(reply.getStatus()).thenReturn(200);
        Mockito.when(reply.getStatusText()).thenReturn("OK");
        Mockito.when(reply.getBody()).thenReturn("sample response");
        Mockito.when(reply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(reply);

        assertSame(headers, response.getHeaders());
        assertEquals("sample response", response.getResponsePhraseAsString().orElseThrow());
        assertEquals("\"text\"", response.getHeader("ETag").orElseThrow());
    }

    @Test
    public void tstBuildResponseWithByteArrayAndHeadersSuccess() throws ZosmfRequestException {
        @SuppressWarnings("unchecked") final HttpResponse<byte[]> reply = Mockito.mock(HttpResponse.class);
        final byte[] bytes = {1, 2, 3};
        final Headers headers = new Headers();
        headers.add("ETag", "\"binary\"");
        Mockito.when(reply.getStatus()).thenReturn(200);
        Mockito.when(reply.getStatusText()).thenReturn("OK");
        Mockito.when(reply.getBody()).thenReturn(bytes);
        Mockito.when(reply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(reply);

        assertSame(headers, response.getHeaders());
        assertArrayEquals(bytes, response.getResponsePhraseAsBytes().orElseThrow());
        assertEquals("\"binary\"", response.getHeader("ETag").orElseThrow());
    }

    @Test
    public void tstBuildResponseWithNoContentAndHeadersSuccess() throws ZosmfRequestException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"updated\"");
        Mockito.when(mockReply.getStatus()).thenReturn(204);
        Mockito.when(mockReply.getStatusText()).thenReturn("No Content");
        Mockito.when(mockReply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(mockReply);

        assertEquals(204, response.getStatusCode().orElseThrow());
        assertEquals("No Content", response.getResponsePhraseAsString().orElseThrow());
        assertSame(headers, response.getHeaders());
        assertEquals("\"updated\"", response.getHeader("ETag").orElseThrow());
    }

    @Test
    public void tstBuildResponseWithNullHeadersSuccess() throws ZosmfRequestException {
        Mockito.when(mockReply.getStatus()).thenReturn(200);
        Mockito.when(mockReply.getStatusText()).thenReturn("OK");
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{}"));
        Mockito.when(mockReply.getHeaders()).thenReturn(null);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(mockReply);

        assertNull(response.getHeaders());
        assertFalse(response.getHeader("ETag").isPresent());
    }

    @Test
    public void tstBuildResponseWithNullBodyAndHeadersSuccess() throws ZosmfRequestException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"empty\"");
        Mockito.when(mockReply.getStatus()).thenReturn(200);
        Mockito.when(mockReply.getStatusText()).thenReturn("OK");
        Mockito.when(mockReply.getBody()).thenReturn(null);
        Mockito.when(mockReply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final Response response = request.buildResponse(mockReply);

        assertFalse(response.hasResponsePhrase());
        assertSame(headers, response.getHeaders());
        assertEquals("\"empty\"", response.getHeader("ETag").orElseThrow());
    }

    @Test
    public void tstBuildResponseWithHeadersOnHttpErrorFailure() {
        final Headers headers = new Headers();
        headers.add("ETag", "\"current\"");
        Mockito.when(mockReply.getStatus()).thenReturn(412);
        Mockito.when(mockReply.getStatusText()).thenReturn("Precondition Failed");
        Mockito.when(mockReply.getBody()).thenReturn(new JsonNode("{}"));
        Mockito.when(mockReply.getHeaders()).thenReturn(headers);

        final ZosmfRequest request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_JSON);
        final ZosmfRequestException exception = assertThrows(ZosmfRequestException.class,
                () -> request.buildResponse(mockReply));

        assertTrue(exception.getMessage().contains("412"));
        assertSame(headers, exception.getResponse().getHeaders());
        assertEquals("\"current\"", exception.getResponse().getHeader("ETag").orElseThrow());
    }

}

