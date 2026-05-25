package Future.Jarvis.controllers;

import Future.Jarvis.dtos.TaskDto;
import Future.Jarvis.security.JarvisUserPrincipal;
import Future.Jarvis.services.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<TaskDto> createTask(@AuthenticationPrincipal JarvisUserPrincipal principal,
                                              @Valid @RequestBody TaskDto taskDto) {
        var createdTask = taskService.createTask(taskDto, principal.userId());
        return ResponseEntity.ok(createdTask);
    }

    @GetMapping
    public ResponseEntity<List<TaskDto>> getTaskByUser(@AuthenticationPrincipal JarvisUserPrincipal principal) {
        var tasks = taskService.getTaskByUser(principal.userId());
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskDto> getTaskById(@AuthenticationPrincipal JarvisUserPrincipal principal,
                                               @PathVariable Long taskId){
        var task = taskService.getTaskById(taskId, principal.userId());
        return ResponseEntity.ok(task);
    }
}
