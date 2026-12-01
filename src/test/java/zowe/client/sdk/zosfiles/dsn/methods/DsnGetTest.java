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
import kong.unirest.core.Headers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.core.ZosConnectionFactory;
import zowe.client.sdk.rest.GetStreamZosmfRequest;
import zowe.client.sdk.rest.Response;
import zowe.client.sdk.rest.ZosmfRequest;
import zowe.client.sdk.rest.exception.ZosmfRequestException;
import zowe.client.sdk.zosfiles.dsn.input.DsnDownloadInputData;
import zowe.client.sdk.zosfiles.dsn.model.Dataset;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.withSettings;

/**
 * Class containing unit tests for DsnGet.
 *
 * @author Frank Giordano
 * @version 7.0
 */
public class DsnGetTest {

    private final ZosConnection connection = ZosConnectionFactory
            .createBasicConnection("1", 443, "1", "1");
    private final ZosConnection tokenConnection = ZosConnectionFactory
            .createTokenConnection("1", 443, new Cookie("hello=hello"));
    private GetStreamZosmfRequest mockGetRequest;
    private GetStreamZosmfRequest mockGetRequestToken;

    @BeforeEach
    public void init() throws ZosmfRequestException {
        mockGetRequest = Mockito.mock(GetStreamZosmfRequest.class);
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success"));
        doCallRealMethod().when(mockGetRequest).setUrl(any());
        doCallRealMethod().when(mockGetRequest).getUrl();

        mockGetRequestToken = Mockito.mock(GetStreamZosmfRequest.class,
                withSettings().useConstructor(tokenConnection));
        Mockito.when(mockGetRequestToken.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success"));
        doCallRealMethod().when(mockGetRequestToken).setHeaders(anyMap());
        doCallRealMethod().when(mockGetRequestToken).setStandardHeaders();
        doCallRealMethod().when(mockGetRequestToken).setUrl(any());
        doCallRealMethod().when(mockGetRequestToken).getHeaders();
        doCallRealMethod().when(mockGetRequestToken).getUrl();
    }

    @Test
    public void tstDsnGetSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().binary(true).build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequest.getUrl());
    }

    @Test
    public void tstDsnGetWithVolumeSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(true)
                .volume("VOL001")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/-(VOL001)/TEST.DATASET", mockGetRequest.getUrl());
    }

    @Test
    public void tstDsnGetTokenSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().binary(true).build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "binary",
                "Accept-Encoding", "gzip",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithMultipleParamsSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(true)
                .encoding(1047L)
                .returnEtag(true)
                .responseTimeout("30")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "binary",
                "Accept-Encoding", "1047",
                "X-IBM-Return-Etag", "true",
                "X-IBM-Response-Timeout", "30",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithOnlyEncodingParamsSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .encoding(1047L)
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "text;fileEncoding=IBM-1047",
                "Accept-Encoding", "1047",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithMultipleParamsWithoutEncodingSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(true)
                .returnEtag(true)
                .responseTimeout("30")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "binary",
                "Accept-Encoding", "gzip",
                "X-IBM-Return-Etag", "true",
                "X-IBM-Response-Timeout", "30",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithMultipleParamsWithoutEncodingAndEtagSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(true)
                .responseTimeout("30")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "binary",
                "Accept-Encoding", "gzip",
                "X-IBM-Response-Timeout", "30",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithMultipleParamsWithoutEncodingAndEtagFalseSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(true)
                .returnEtag(false)
                .responseTimeout("30")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "X-IBM-Data-Type", "binary",
                "Accept-Encoding", "gzip",
                "X-IBM-Response-Timeout", "30",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetTokenWithMultipleParamsWithoutEncodingAndBinaryAndEtagFalseSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequestToken);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .binary(false)
                .returnEtag(false)
                .responseTimeout("30")
                .build();
        final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData);
        assertEquals(Map.of(
                "Accept-Encoding", "gzip",
                "X-IBM-Response-Timeout", "30",
                "X-CSRF-ZOSMF-HEADER", "true",
                "Content-Type", "application/json"
        ), mockGetRequestToken.getHeaders());
        assertEquals("test data", new String(inputStream.readAllBytes()));
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET", mockGetRequestToken.getUrl());
    }

    @Test
    public void tstDsnGetSecondaryConstructorWithValidRequestTypeSuccess() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final ZosmfRequest request = Mockito.mock(GetStreamZosmfRequest.class);
        final DsnGet dsnGet = new DsnGet(connection, request);
        assertNotNull(dsnGet);
    }

    @Test
    public void tstDsnGetSecondaryConstructorWithNullConnectionFailure() {
        final ZosmfRequest request = Mockito.mock(GetStreamZosmfRequest.class);
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnGet(null, request)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstDsnGetSecondaryConstructorWithNullRequestFailure() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnGet(connection, null)
        );
        assertEquals("request is null", exception.getMessage());
    }

    @Test
    public void tstDsnGetSecondaryConstructorWithInvalidRequestTypeFailure() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final ZosmfRequest request = Mockito.mock(ZosmfRequest.class); // Not a GetZosmfRequest
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new DsnGet(connection, request)
        );
        assertEquals("GET_STREAM request type required", exception.getMessage());
    }

    @Test
    public void tstDsnGetPrimaryConstructorWithValidConnectionSuccess() {
        final ZosConnection connection = Mockito.mock(ZosConnection.class);
        final DsnGet dsnGet = new DsnGet(connection);
        assertNotNull(dsnGet);
    }

    @Test
    public void tstDsnGetPrimaryConstructorWithNullConnectionFailure() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new DsnGet(null)
        );
        assertEquals("connection is null", exception.getMessage());
    }

    @Test
    public void tstGetDsnInfoSuccess() throws Exception {
        final Dataset mockDataset = new Dataset("TEST.DATA.SET", "", "", "", "",
                "", "", "", "", "", "", "", "", "", "",
                "", "", "", "");
        final List<Dataset> mockList = Collections.singletonList(mockDataset);

        try (MockedConstruction<DsnList> mocked = Mockito.mockConstruction(DsnList.class,
                (mock, context) ->
                        Mockito.when(mock.getDatasets(Mockito.anyString(), Mockito.any()))
                                .thenReturn(mockList))) {

            DsnGet dsnGet = new DsnGet(connection);
            Dataset result = dsnGet.getDsnInfo("TEST.DATA.SET");

            assertNotNull(result);
            assertEquals("TEST.DATA.SET", result.getDsname());
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    public void tstGetDsnInfoDatasetNotFoundFailure() {
        try (MockedConstruction<DsnList> ignored = Mockito.mockConstruction(DsnList.class,
                (mock, context) -> Mockito.when(mock.getDatasets(Mockito.anyString(), Mockito.any()))
                        .thenReturn(Collections.emptyList()))) {

            final DsnGet dsnGet = new DsnGet(connection);
            ZosmfRequestException exception = assertThrows(ZosmfRequestException.class,
                    () -> dsnGet.getDsnInfo("TEST.DATA.SET"));
            assertEquals("dataset not found", exception.getMessage());
        }
    }

    @Test
    public void tstGetDsnInfoInvalidDatasetNameFailure() {
        final DsnGet dsnGet = new DsnGet(connection);
        assertThrows(IllegalArgumentException.class, () -> dsnGet.getDsnInfo("BADNAME"));
    }

    @Test
    public void tstGetDsnInfoBlankDatasetNameFailure() {
        final DsnGet dsnGet = new DsnGet(connection);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> dsnGet.getDsnInfo(" "));
        assertEquals("datasetName not specified", ex.getMessage());
    }


    @Test
    public void tstGetEtagBeforeGetSuccess() {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        assertNull(dsnGet.getEtag());
    }

    @Test
    public void tstDsnGetWithEtagSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"123456\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success", null, headers));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
            assertEquals("\"123456\"", dsnGet.getEtag());
        }
        Mockito.verify(mockGetRequest).setHeaders(Mockito.argThat(
                values -> "true".equals(values.get("X-IBM-Return-Etag"))));
    }

    @Test
    public void tstDsnGetWithoutEtagSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("Content-Type", "text/plain");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success", null, headers));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
            assertNull(dsnGet.getEtag());
        }
    }

    @Test
    public void tstDsnGetWithMultipleEtagValuesSuccess() throws ZosmfRequestException, IOException {
        final Headers firstHeaders = new Headers();
        firstHeaders.add("ETag", "\"first\"");
        final Headers secondHeaders = new Headers();
        secondHeaders.add("ETag", "\"second\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("first data".getBytes(), 200, "success", null, firstHeaders),
                new Response("second data".getBytes(), 200, "success", null, secondHeaders));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("first data", new String(inputStream.readAllBytes()));
            assertEquals("\"first\"", dsnGet.getEtag());
        }
        try (final InputStream inputStream = dsnGet.get("TEST.OTHER", downloadInputData)) {
            assertEquals("second data", new String(inputStream.readAllBytes()));
            assertEquals("\"second\"", dsnGet.getEtag());
        }
    }

    @Test
    public void tstDsnGetEtagResetOnMissingHeaderSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"first\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("first data".getBytes(), 200, "success", null, headers),
                new Response("second data".getBytes(), 200, "success"));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("first data", new String(inputStream.readAllBytes()));
            assertEquals("\"first\"", dsnGet.getEtag());
        }
        try (final InputStream inputStream = dsnGet.get("TEST.OTHER", downloadInputData)) {
            assertEquals("second data", new String(inputStream.readAllBytes()));
            assertNull(dsnGet.getEtag());
        }
    }

    @Test
    public void tstDsnGetEtagResetOnRequestFailureSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"first\"");
        final ZosmfRequestException failure = new ZosmfRequestException("request failed");
        Mockito.when(mockGetRequest.executeRequest())
                .thenReturn(new Response("test data".getBytes(), 200, "success", null, headers))
                .thenThrow(failure);
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
            assertEquals("\"first\"", dsnGet.getEtag());
        }
        assertSame(failure, assertThrows(ZosmfRequestException.class,
                () -> dsnGet.get("TEST.OTHER", downloadInputData)));
        assertNull(dsnGet.getEtag());
    }

    @Test
    public void tstDsnGetEtagResetOnMissingResponsePhraseFailure() throws ZosmfRequestException, IOException {
        final Headers firstHeaders = new Headers();
        firstHeaders.add("ETag", "\"first\"");
        final Headers secondHeaders = new Headers();
        secondHeaders.add("ETag", "\"second\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success", null, firstHeaders),
                new Response(null, 200, "success", null, secondHeaders));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
            assertEquals("\"first\"", dsnGet.getEtag());
        }
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> dsnGet.get("TEST.OTHER", downloadInputData));
        assertEquals("no dsn get response phrase", exception.getMessage());
        assertNull(dsnGet.getEtag());
    }

    @Test
    public void tstDsnGetWithMemberEtagSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"member\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("member data".getBytes(), 200, "success", null, headers));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(true).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET(MEMBER)", downloadInputData)) {
            assertEquals("member data", new String(inputStream.readAllBytes()));
            assertEquals("\"member\"", dsnGet.getEtag());
        }
    }

    @Test
    public void tstDsnGetWithEtagWithoutRequestingEtagSuccess() throws ZosmfRequestException, IOException {
        final Headers headers = new Headers();
        headers.add("ETag", "\"123456\"");
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(
                new Response("test data".getBytes(), 200, "success", null, headers));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder()
                .returnEtag(false).build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
            assertEquals("\"123456\"", dsnGet.getEtag());
        }
        Mockito.verify(mockGetRequest).setHeaders(Mockito.argThat(
                values -> !values.containsKey("X-IBM-Return-Etag")));
    }

    @Test
    public void tstDsnGetWithNullTargetNameFailure() throws ZosmfRequestException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        assertThrows(IllegalArgumentException.class, () -> dsnGet.get(null, downloadInputData));
        Mockito.verify(mockGetRequest, Mockito.never()).executeRequest();
    }

    @Test
    public void tstDsnGetWithBlankTargetNameFailure() throws ZosmfRequestException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        assertThrows(IllegalArgumentException.class, () -> dsnGet.get(" ", downloadInputData));
        Mockito.verify(mockGetRequest, Mockito.never()).executeRequest();
    }

    @Test
    public void tstDsnGetWithNullDownloadInputDataFailure() throws ZosmfRequestException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final NullPointerException exception = assertThrows(NullPointerException.class,
                () -> dsnGet.get("TEST.DATASET", null));
        assertEquals("downloadInputData is null", exception.getMessage());
        Mockito.verify(mockGetRequest, Mockito.never()).executeRequest();
    }

    @Test
    public void tstDsnGetWithMissingResponsePhraseFailure() throws ZosmfRequestException {
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(new Response(null, 200, "success"));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> dsnGet.get("TEST.DATASET", downloadInputData));
        assertEquals("no dsn get response phrase", exception.getMessage());
    }

    @Test
    public void tstDsnGetWithEmptyByteArraySuccess() throws ZosmfRequestException, IOException {
        Mockito.when(mockGetRequest.executeRequest()).thenReturn(new Response(new byte[0], 200, "success"));
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET", downloadInputData)) {
            assertArrayEquals(new byte[0], inputStream.readAllBytes());
        }
    }

    @Test
    public void tstDsnGetWithRequestExceptionFailure() throws ZosmfRequestException {
        final ZosmfRequestException failure = new ZosmfRequestException("request failed");
        Mockito.when(mockGetRequest.executeRequest()).thenThrow(failure);
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        assertSame(failure, assertThrows(ZosmfRequestException.class,
                () -> dsnGet.get("TEST.DATASET", downloadInputData)));
    }

    @Test
    public void tstDsnGetWithMemberSuccess() throws ZosmfRequestException, IOException {
        final DsnGet dsnGet = new DsnGet(connection, mockGetRequest);
        final DsnDownloadInputData downloadInputData = new DsnDownloadInputData.Builder().build();
        try (final InputStream inputStream = dsnGet.get("TEST.DATASET(MEMBER)", downloadInputData)) {
            assertEquals("test data", new String(inputStream.readAllBytes()));
        }
        assertEquals("https://1:443/zosmf/restfiles/ds/TEST.DATASET(MEMBER)",
                mockGetRequest.getUrl());
    }

    @Test
    public void tstGetDsnInfoWithNullDatasetNameFailure() {
        final DsnGet dsnGet = new DsnGet(connection);
        final NullPointerException exception = assertThrows(NullPointerException.class,
                () -> dsnGet.getDsnInfo(null));
        assertEquals("datasetName is null", exception.getMessage());
    }

    @Test
    public void tstGetDsnInfoWithMultipleDatasetsSuccess() throws ZosmfRequestException {
        final Dataset otherDataset = Mockito.mock(Dataset.class);
        final Dataset targetDataset = Mockito.mock(Dataset.class);
        Mockito.when(otherDataset.getDsname()).thenReturn("TEST.DATA.OTHER");
        Mockito.when(targetDataset.getDsname()).thenReturn("TEST.DATA.SET");
        try (MockedConstruction<DsnList> mocked = Mockito.mockConstruction(DsnList.class,
                (mock, context) -> Mockito.when(mock.getDatasets(Mockito.anyString(), Mockito.any()))
                        .thenReturn(List.of(otherDataset, targetDataset)))) {
            final DsnGet dsnGet = new DsnGet(connection);
            assertSame(targetDataset, dsnGet.getDsnInfo("TEST.DATA.SET"));
            assertEquals(1, mocked.constructed().size());
            Mockito.verify(mocked.constructed().get(0)).getDatasets(Mockito.eq("TEST.DATA"), Mockito.any());
        }
    }

}
