package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.TaskId;
import br.net.galdino.taskmanager.domain.TaskNotFoundException;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.springframework.stereotype.Service;

@Service
public class GetTaskByIdUseCase {

    private final TaskRepository repository;

    public GetTaskByIdUseCase(TaskRepository repository){
        this.repository = repository;
    }

    public TaskOutput execute(TaskId id){
        return repository.findById(id)
                .map(TaskOutput::from)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

}
