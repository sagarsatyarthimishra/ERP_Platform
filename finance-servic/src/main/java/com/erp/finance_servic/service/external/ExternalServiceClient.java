package com.erp.finance_servic.service.external;

import com.erp.finance_servic.client.ClientServiceClient;
import com.erp.finance_servic.client.ProjectServiceClient;
import com.erp.finance_servic.dto.invoice.response.ClientResponse;
import com.erp.finance_servic.dto.invoice.response.ProjectResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExternalServiceClient {

    private final ProjectServiceClient projectServiceClient;
    private final ClientServiceClient clientServiceClient;

    @Value("${internal.api.key}")
    private String internalApiKey;

    public ProjectResponse getProjectById(String projectId) {
        try {
            return projectServiceClient.getProjectById(projectId, internalApiKey);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch project details: " + e.getMessage(), e);
        }
    }

    public ClientResponse getClientById(String clientId) {
        try {
            // First try the simple endpoint (may return minimal fields)
            ClientResponse client = clientServiceClient.getClientById(clientId, internalApiKey);

            // If the returned object seems partial (no email/companyName/mobile), try search endpoint as fallback
            boolean partial = (client.getEmail() == null || client.getEmail().isBlank())
                    && (client.getCompanyName() == null || client.getCompanyName().isBlank())
                    && (client.getMobile() == null || client.getMobile().isBlank());

            if (!partial) {
                return client;
            }

            // Fallback: call search endpoint and find matching clientId
            List<ClientResponse> list = clientServiceClient.searchClients(clientId, null, internalApiKey);
            if (list != null && !list.isEmpty()) {
                // try to find exact match by clientId (some DTOs include clientId field)
                for (ClientResponse c : list) {
                    // If there is a clientId property in DTO, compare; else use name/email heuristics
                    // Many client DTOs include email/company so pick the first non-empty with more details
                    if ((c.getEmail() != null && !c.getEmail().isBlank())
                            || (c.getCompanyName() != null && !c.getCompanyName().isBlank())) {
                        return c;
                    }
                }
                // if none with richer details, return first as last resort
                return list.get(0);
            }

            // else return the initial minimal client (at least name)
            return client;
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch client details: " + e.getMessage(), e);
        }
    }
}
