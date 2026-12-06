package com.realestate.ai.controller;

import com.realestate.ai.dto.AgentWorkflowResponse;
import com.realestate.ai.service.RealEstateAgentWorkflowService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
public class AgentWorkflowController {

    private final RealEstateAgentWorkflowService workflowService;

    public AgentWorkflowController(
            RealEstateAgentWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/workflow")
    public ResponseEntity<AgentWorkflowResponse> processMessage(
            @RequestBody String message) {

        AgentWorkflowResponse response =
                workflowService.processCustomerMessage(message);

        return ResponseEntity.ok(response);
    }
}

