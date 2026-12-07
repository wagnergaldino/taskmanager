package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class GetTaskByIdUseCaseTest {

    @Mock
    private TaskRepository repository;

    private GetTaskByIdUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetTaskByIdUseCase(repository);
    }

    private Task taskWith(TaskId id, String title, Optional<String> description, TaskStatus status) {
        Task task = new Task(title, description);
        task.setId(id);
        task.setStatus(status);
        return task;
    }

    @Nested
    @DisplayName("execute() — task found")
    class TaskFound {

        @Test
        @DisplayName("returns a TaskOutput mapped from the found task")
        void returnsMappedOutput() {
            TaskId id = new TaskId();
            Task task = taskWith(id, "Do the thing",
                    Optional.of("with detail"), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));

            TaskOutput output = useCase.execute(id);

            assertThat(output).isEqualTo(TaskOutput.from(task));
        }

        @Test
        @DisplayName("output fields reflect the task's id, title, description and status")
        void outputFieldsMatchTask() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000042"));
            Task task = taskWith(id, "Write tests",
                    Optional.of("cover the use case"), TaskStatus.IN_PROGRESS);
            when(repository.findById(id)).thenReturn(Optional.of(task));

            TaskOutput output = useCase.execute(id);

            assertThat(output.id()).isEqualTo(id.id().toString());
            assertThat(output.title()).isEqualTo("Write tests");
            assertThat(output.description()).contains("cover the use case");
            assertThat(output.status()).isEqualTo(TaskStatus.IN_PROGRESS.name());
        }

        @Test
        @DisplayName("preserves an empty description")
        void preservesEmptyDescription() {
            TaskId id = new TaskId();
            Task task = taskWith(id, "No description", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));

            TaskOutput output = useCase.execute(id);

            assertThat(output.description()).isEmpty();
        }

        @Test
        @DisplayName("queries the repository with the exact id supplied")
        void queriesWithExactId() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            when(repository.findById(id)).thenReturn(Optional.of(
                    taskWith(id, "t", Optional.empty(), TaskStatus.PENDING)));

            useCase.execute(id);

            verify(repository, times(1)).findById(id);
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("execute() — task not found")
    class TaskNotFound {

        @Test
        @DisplayName("throws TaskNotFoundException when repository returns empty")
        void throwsWhenMissing() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class);
        }

        @Test
        @DisplayName("exception message contains the requested id")
        void exceptionMessageContainsId() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000099"));
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class)
                    .hasMessage("Task with id " + id + " not found");
        }

        @Test
        @DisplayName("only queries the repository once and nothing else")
        void onlyQueriesOnce() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class);

            verify(repository, times(1)).findById(id);
            verifyNoMoreInteractions(repository);
        }

        @Test
        @DisplayName("does not swallow other repository exceptions")
        void propagatesRepositoryFailure() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenThrow(new IllegalStateException("boom"));

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("boom");
        }
    }

    @Nested
    @DisplayName("execute() — edge cases")
    class EdgeCases {

        @Test
        @DisplayName("null id is forwarded to findById; empty result surfaces as TaskNotFoundException")
        void nullId() {
            when(repository.findById(null)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(null))
                    .isInstanceOf(TaskNotFoundException.class)
                    .hasMessage("Task with id null not found");

            verify(repository).findById(null);
        }

        @Test
        @DisplayName("null id with a repository hit returns the mapped output")
        void nullIdWithHit() {
            TaskId someId = new TaskId();
            Task task = taskWith(someId, "t", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(null)).thenReturn(Optional.of(task));

            TaskOutput output = useCase.execute(null);

            assertThat(output.id()).isEqualTo(someId.id().toString());
        }
    }
}