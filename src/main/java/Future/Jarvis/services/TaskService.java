package Future.Jarvis.services;

import Future.Jarvis.dtos.TaskDto;
import Future.Jarvis.entities.Tasks;
import Future.Jarvis.exceptions.ResourceNotFoundException;
import Future.Jarvis.repositories.TaskRepository;
import Future.Jarvis.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskDto createTask(TaskDto taskDto, Long userId){
        var user = userRepository.findById(userId).orElseThrow(
                ()-> new ResourceNotFoundException
                        ("User with id " + userId + " not found"));
        var task = new Tasks();
        task.setTitle(taskDto.getTitle());
        task.setDescription(taskDto.getDescription() == null ? "" : taskDto.getDescription());
        task.setCompleted(taskDto.isCompleted());
        task.setUser(user);
        var savedTask = taskRepository.save(task);
        return toDto(savedTask);
    }

    public List<TaskDto> getTaskByUser(Long userId){
       var tasks = taskRepository.findByUserId(userId);
       return tasks.stream().map(this::toDto).toList();
    }

    public TaskDto getTaskById(Long taskId, Long userId){
        var task = taskRepository.findByIdAndUserId(taskId, userId).orElseThrow(
                ()-> new ResourceNotFoundException
                        ("Task with id " + taskId + " not found"));
        return toDto(task);
    }

    private TaskDto toDto(Tasks task) {
        TaskDto dto = new TaskDto(task.getTitle(), task.getDescription());
        dto.setId(task.getId());
        dto.setCompleted(task.isCompleted());
        return dto;
    }
}
