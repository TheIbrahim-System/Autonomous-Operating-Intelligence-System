package Future.Jarvis.controllers;

import Future.Jarvis.dtos.AgentRequestDto;
import Future.Jarvis.dtos.AgentResultDto;
import Future.Jarvis.security.JarvisUserPrincipal;
import Future.Jarvis.services.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @PostMapping("/ask")
    public ResponseEntity<AgentResultDto> ask(@AuthenticationPrincipal JarvisUserPrincipal principal,
                                              @Valid @RequestBody AgentRequestDto request) {
        AgentResultDto response = agentService.process(request.input(), principal.userId());
        return ResponseEntity.ok(response);
    }
}