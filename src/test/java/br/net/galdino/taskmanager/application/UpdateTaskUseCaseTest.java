package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.input.UpdateTaskInput;
import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class UpdateTaskUseCaseTest {

    @Mock
    private TaskRepository repository;

    private UpdateTaskUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateTaskUseCase(repository);
    }

    private Task existingTask(TaskId id, String title, Optional<String> description, TaskStatus status) {
        Task task = new Task(title, description);
        task.setId(id);
        task.setStatus(status);
        return task;
    }

    private UpdateTaskInput input() {
        return new UpdateTaskInput(
                Optional.of("updated title"),
                Optional.of("updated description"),
                Optional.of(TaskStatus.IN_PROGRESS));
    }

    @Nested
    @DisplayName("execute() — task exists")
    class TaskExists {

        @Test
        @DisplayName("returns a TaskOutput reflecting the updated fields")
        void returnsUpdatedOutput() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            TaskOutput output = useCase.execute(id, input());

            assertThat(output.id()).isEqualTo(id.id().toString());
            assertThat(output.title()).isEqualTo("updated title");
            assertThat(output.description()).contains("updated description");
            assertThat(output.status()).isEqualTo(TaskStatus.IN_PROGRESS.name());
        }

        @Test
        @DisplayName("mutates the domain object with the input's title, description and status")
        void mutatesTaskBeforeSaving() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.of("old desc"), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            useCase.execute(id, input());

            assertThat(task.getTitle()).isEqualTo("updated title");
            assertThat(task.getDescription()).contains("updated description");
            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getId()).isEqualTo(id); // id is not changed by update()
        }

        @Test
        @DisplayName("persists the same task instance that was mutated")
        void persistsMutatedInstance() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            useCase.execute(id, input());

            ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue()).isSameAs(task);
        }

        @Test
        @DisplayName("calls findById then save, in that order")
        void findBeforeSave() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            useCase.execute(id, input());

            var inOrder = inOrder(repository);
            inOrder.verify(repository).findById(id);
            inOrder.verify(repository).save(task);
            verifyNoMoreInteractions(repository);
        }

        @Test
        @DisplayName("treats Optional.empty() description as 'leave unchanged'")
        void emptyDescriptionLeavesFieldUnchanged() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.of("old desc"), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            useCase.execute(id,
                    new UpdateTaskInput(Optional.of("new title"),
                            Optional.empty(),
                            Optional.of(TaskStatus.COMPLETED)));

            assertThat(task.getDescription()).contains("old desc");
            assertThat(task.getTitle()).isEqualTo("new title");
            assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        }

        @Test
        @DisplayName("treats Optional.of(description) as 'set the description'")
        void presentDescriptionReplacesField() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.of("old desc"), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            useCase.execute(id,
                    new UpdateTaskInput(Optional.of("new title"),
                            Optional.of("new desc"),
                            Optional.of(TaskStatus.COMPLETED)));

            assertThat(task.getDescription()).contains("new desc");
        }
    }

    @Nested
    @DisplayName("execute() — task does not exist")
    class TaskDoesNotExist {

        @Test
        @DisplayName("throws TaskNotFoundException when the task is unknown")
        void throwsWhenMissing() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id, input()))
                    .isInstanceOf(TaskNotFoundException.class)
                    .hasMessage("Task with id " + id + " not found");
        }

        @Test
        @DisplayName("never mutates, saves, or deletes when the task is missing")
        void noSideEffectsWhenMissing() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id, input()))
                    .isInstanceOf(TaskNotFoundException.class);

            verify(repository).findById(id);
            verify(repository, never()).save(any());
            verify(repository, never()).delete(any());
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("execute() — failure modes and validation")
    class FailureModes {

        @Test
        @DisplayName("propagates a repository failure from findById")
        void propagatesFindFailure() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenThrow(new IllegalStateException("boom"));

            assertThatThrownBy(() -> useCase.execute(id, input()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("boom");

            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("propagates a repository failure from save, and the task is left mutated")
        void propagatesSaveFailure() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenThrow(new IllegalStateException("write failed"));

            assertThatThrownBy(() -> useCase.execute(id, input()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("write failed");

            // The domain object is already mutated before save() is called, so a save
            // failure leaves the in-memory task in the "updated" state. Documented,
            // not endorsed: a transaction boundary or a copy-then-save pattern would
            // fix this.
            assertThat(task.getTitle()).isEqualTo("updated title");
            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        }

        @Test
        @DisplayName("accepts an empty Optional title without mutating it")
        void emptyOptionalTitleIsAccepted() {
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(task);

            TaskOutput output = useCase.execute(id,
                    new UpdateTaskInput(Optional.empty(), Optional.empty(), Optional.of(TaskStatus.COMPLETED)));

            assertThat(task.getTitle()).isEqualTo("old");
        }
    }

    @Nested
    @DisplayName("execute() — save() return contract")
    class SaveReturnContract {

        @Test
        @DisplayName("uses the object returned by save() to build the TaskOutput")
        void outputBuiltFromSaveReturnValue() {
            // The use case builds the output from `repository.save(task)`, not from
            // the local variable. This test pins that contract down explicitly.
            TaskId id = new TaskId();
            Task local = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            Task returned = existingTask(id, "from repo", Optional.of("from repo"), TaskStatus.COMPLETED);
            when(repository.findById(id)).thenReturn(Optional.of(local));
            when(repository.save(local)).thenReturn(returned);

            TaskOutput output = useCase.execute(id, input());

            assertThat(output.title()).isEqualTo("from repo");
            assertThat(output.status()).isEqualTo(TaskStatus.COMPLETED.name());
        }

        @Test
        @DisplayName("(known bug) NPEs if save() returns null — matches InMemoryTaskRepository behavior")
        void nullFromSaveCausesNpe() {
            // Regression guard for the current production bug: InMemoryTaskRepository.save
            // returns null. When that real repository is wired in, this use case will
            // NPE in TaskOutput.from(null). Reproduce with a mocked repository that
            // returns null, then fix both sides and flip this test.
            TaskId id = new TaskId();
            Task task = existingTask(id, "old", Optional.empty(), TaskStatus.PENDING);
            when(repository.findById(id)).thenReturn(Optional.of(task));
            when(repository.save(task)).thenReturn(null);

            assertThatThrownBy(() -> useCase.execute(id, input()))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}