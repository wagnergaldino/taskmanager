package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.input.UpdateTaskInput;
import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.Task;
import br.net.galdino.taskmanager.domain.TaskId;
import br.net.galdino.taskmanager.domain.TaskNotFoundException;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.springframework.stereotype.Service;

@Service
public class UpdateTaskUseCase {

    private final TaskRepository repository;

    public UpdateTaskUseCase(TaskRepository repository){
        this.repository = repository;
    }

    public TaskOutput execute(TaskId id, UpdateTaskInput input){
        Task task = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        task.update(input.title(), input.description(), input.status());
        var updated = repository.save(task);
        return TaskOutput.from(updated);

    }

}
