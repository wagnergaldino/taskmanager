package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GetTaskUseCase {

    private final TaskRepository repository;

    public GetTaskUseCase(TaskRepository repository){
        this.repository = repository;
    }

    public List<TaskOutput> execute(){
        return repository.findAll().stream().map(TaskOutput::from).toList();
    }

}
