package com.sms.enrollment.client;

import com.sms.enrollment.exception.ReferenceNotFoundException;
import com.sms.enrollment.exception.ServiceUnavailableException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

final class RemoteResource {

    private RemoteResource() {
    }

    /**
     * GETs the resource and ignores the body: only its existence matters. 404 means it does not exist; any other
     * failure means we cannot tell, so the enrollment must not be created.
     */
    static void requireExists(RestClient client, String path, String resourceName, Long id) {
        try {
            client.get().uri(path, id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ReferenceNotFoundException(resourceName, id);
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException(resourceName, ex);
        }
    }
}
