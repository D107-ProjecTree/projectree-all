package com.ssafy.projectree.domain.ai.service;

import com.ssafy.projectree.domain.ai.dto.AiCandidateCreateDto;
import com.ssafy.projectree.domain.ai.dto.AiNodeCreateDto;
import com.ssafy.projectree.domain.ai.dto.AiPortfolioGenerateDto;
import com.ssafy.projectree.domain.ai.dto.AiTechRecommendDto;
import org.springframework.stereotype.Service;

@Service
public class MockInferenceService implements InferenceService {

    @Override
    public AiCandidateCreateDto.Response generateCandidate(AiCandidateCreateDto.Request request) {
        simulateLatency(3000);
        return AiCandidateCreateDto.Response.builder().build();
    }

    @Override
    public AiNodeCreateDto.Response generateNode(AiNodeCreateDto.Request request) {
        simulateLatency(3000);
        return AiNodeCreateDto.Response.builder().build();
    }

    @Override
    public AiTechRecommendDto.Response recommendTechStack(AiTechRecommendDto.Request request) {
        simulateLatency(4000);
        return AiTechRecommendDto.Response.builder().build();
    }

    @Override
    public AiPortfolioGenerateDto.Response generatePortfolio(AiPortfolioGenerateDto.Request request) {
        simulateLatency(4000);
        return AiPortfolioGenerateDto.Response.builder().build();
    }

    private void simulateLatency(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Simulation interrupted", e);
        }
    }
}
