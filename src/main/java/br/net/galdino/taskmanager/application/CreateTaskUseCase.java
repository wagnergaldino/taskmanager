package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.input.CreateTaskInput;
import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.Task;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.springframework.stereotype.Service;

@Service
public class CreateTaskUseCase {

    private final TaskRepository repository;

    CreateTaskUseCase(TaskRepository repository){
        this.repository = repository;
    }

    public TaskOutput execute(CreateTaskInput input){

        var task = new Task(input.title(), input.description());
        var saved = repository.save(task);
        return TaskOutput.from(task);

    }

}
