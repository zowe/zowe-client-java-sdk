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

import zowe.client.sdk.core.ZosConnection;
import zowe.client.sdk.rest.*;
import zowe.client.sdk.rest.exception.ZosmfRequestException;
import zowe.client.sdk.rest.type.ZosmfRequestType;
import zowe.client.sdk.utility.EncodeUtils;
import zowe.client.sdk.utility.EtagUtils;
import zowe.client.sdk.utility.ValidateUtils;
import zowe.client.sdk.zosfiles.ZosFilesConstants;

import java.util.Map;

/**
 * Provides write dataset and member functionality
 * <p>
 * <a href="https://www.ibm.com/docs/en/zos/3.2.0?topic=interface-write-data-zos-data-set-member">z/OSMF REST API</a>
 *
 * @author Leonid Baranov
 * @author Frank Giordano
 * @version 7.0
 */
public class DsnWrite {

    private final ZosConnection connection;
    private final ZosmfRequest request;
    private String etag;

    /**
     * DsnWrite Constructor
     *
     * @param connection for connection information, see ZosConnection object
     */
    public DsnWrite(final ZosConnection connection) {
        ValidateUtils.checkNullParameter(connection, "connection");
        this.connection = connection;
        this.request = ZosmfRequestFactory.buildRequest(connection, ZosmfRequestType.PUT_TEXT);
    }

    /**
     * Alternative DsnWrite constructor with ZoweRequest object. This is mainly used for internal code unit testing
     * with Mockito, and it is not recommended to be used by the larger community.
     * <p>
     * This constructor is package-private visibility.
     *
     * @param connection for connection information, see ZosConnection object
     * @param request    a {@link PutTextZosmfRequest} implementation object
     */
    DsnWrite(final ZosConnection connection, final ZosmfRequest request) {
        ValidateUtils.checkNullParameter(connection, "connection");
        ValidateUtils.checkNullParameter(request, "request");
        if (!(request instanceof PutTextZosmfRequest)) {
            throw new IllegalStateException("PUT_TEXT request type required");
        }
        this.connection = connection;
        this.request = request;
    }

    /**
     * Replaces the content of a member of a partitioned data set (PDS or PDSE) with new content.
     * A new dataset member will be created if the specified dataset member does not exist.
     *
     * @param datasetName dataset name of where the member is located (e.g. 'DATASET.LIB')
     * @param memberName  name of member to add new content
     * @param content     new content
     * @return http response object
     * @throws ZosmfRequestException request error state
     */
    public Response write(final String datasetName, final String memberName, final String content)
            throws ZosmfRequestException {
        ValidateUtils.checkIllegalParameter(datasetName, "datasetName");
        ValidateUtils.checkIllegalParameter(memberName, "memberName");

        return write(String.format("%s(%s)", datasetName, memberName), content);
    }

    /**
     * Replaces the content of an existing sequential data set with new content.
     *
     * @param datasetName sequential dataset (e.g. 'DATASET.LIB')
     * @param content     new content
     * @return http response object
     * @throws ZosmfRequestException request error state
     */
    public Response write(final String datasetName, final String content) throws ZosmfRequestException {
        ValidateUtils.checkIllegalParameter(datasetName, "datasetName");
        ValidateUtils.checkNullParameter(content, "content");

        final String url = connection.getZosmfUrl() +
                ZosFilesConstants.RESOURCE +
                ZosFilesConstants.RES_DS_FILES +
                UrlConstants.URL_PATH_DELIM +
                EncodeUtils.encodeURIComponent(datasetName);

        request.setUrl(url);
        request.setBody(content);

        request.setHeaders(etag != null
                ? Map.of("If-Match", etag)
                : Map.of());

        try {
            return request.executeRequest();
        } catch (ZosmfRequestException e) {
            throw EtagUtils.toEtagException(e, etag);
        } finally {
            this.etag = null;
        }
    }

    /**
     * Set the ETag value used for conditional write processing.
     * <p>
     * The ETag is supplied through the HTTP If-Match request header
     * to prevent overwriting content that has been modified since
     * its retrieval.
     * <p>
     * The ETag applies only to the next write request and is cleared
     * before the request is executed, regardless of its outcome.
     *
     * @param etag ETag value obtained from a previous content retrieval,
     *             or null to clear the configured value
     */
    public void setEtag(final String etag) {
        if (etag != null) {
            ValidateUtils.checkIllegalParameter(etag, "etag");
        }
        this.etag = etag;
    }

}
