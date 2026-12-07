package br.net.galdino.taskmanager.infrastructure.http.request;

import br.net.galdino.taskmanager.application.input.UpdateTaskInput;
import br.net.galdino.taskmanager.domain.TaskStatus;

import java.util.Optional;

public record UpdateTaskRequest(
        Optional<String> title
        , Optional<String> description
        , Optional<String> status) {
    public UpdateTaskInput toInput(){
        return new UpdateTaskInput(title, description, status.map(TaskStatus::valueOf));
    }
}
