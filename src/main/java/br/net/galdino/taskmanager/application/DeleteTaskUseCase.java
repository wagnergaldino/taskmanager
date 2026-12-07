package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.domain.TaskId;
import br.net.galdino.taskmanager.domain.TaskNotFoundException;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.springframework.stereotype.Service;

@Service
public class DeleteTaskUseCase {

    private final TaskRepository repository;

    public DeleteTaskUseCase(TaskRepository repository){
        this.repository = repository;
    }

    public void execute(TaskId taskId){
        if(repository.findById(taskId).isEmpty()){
            throw new TaskNotFoundException(taskId);
        }

        repository.delete(taskId);
    }
}
