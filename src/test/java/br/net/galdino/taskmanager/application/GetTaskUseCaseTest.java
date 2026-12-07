package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.Task;
import br.net.galdino.taskmanager.domain.TaskId;
import br.net.galdino.taskmanager.domain.TaskRepository;
import br.net.galdino.taskmanager.domain.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class GetTaskUseCaseTest {

    @Mock
    private TaskRepository repository;

    private GetTaskUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetTaskUseCase(repository);
    }

    private Task taskWith(TaskId id, String title, Optional<String> description, TaskStatus status) {
        Task task = new Task(title, description);
        task.setId(id);
        task.setStatus(status);
        return task;
    }

    @Nested
    @DisplayName("execute() — repository returns tasks")
    class RepositoryReturnsTasks {

        @Test
        @DisplayName("maps every task to a TaskOutput, preserving order")
        void mapsEveryTask() {
            TaskId id1 = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            TaskId id2 = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
            Task t1 = taskWith(id1, "first", Optional.of("desc 1"), TaskStatus.PENDING);
            Task t2 = taskWith(id2, "second", Optional.empty(), TaskStatus.IN_PROGRESS);

            when(repository.findAll()).thenReturn(List.of(t1, t2));

            List<TaskOutput> result = useCase.execute();

            assertThat(result).hasSize(2);
            assertThat(result).containsExactly(TaskOutput.from(t1), TaskOutput.from(t2));
        }

        @Test
        @DisplayName("output fields reflect each task's id, title, description and status")
        void outputFieldsMatchTasks() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000042"));
            Task task = taskWith(id, "Write tests",
                    Optional.of("cover mapping"), TaskStatus.COMPLETED);
            when(repository.findAll()).thenReturn(List.of(task));

            List<TaskOutput> result = useCase.execute();

            assertThat(result).singleElement().satisfies(out -> {
                assertThat(out.id()).isEqualTo(id.id().toString());
                assertThat(out.title()).isEqualTo("Write tests");
                assertThat(out.description()).contains("cover mapping");
                assertThat(out.status()).isEqualTo(TaskStatus.COMPLETED.name());
            });
        }

        @Test
        @DisplayName("preserves an empty description as Optional.empty()")
        void preservesEmptyDescription() {
            Task task = taskWith(new TaskId(), "no desc", Optional.empty(), TaskStatus.PENDING);
            when(repository.findAll()).thenReturn(List.of(task));

            List<TaskOutput> result = useCase.execute();

            assertThat(result).singleElement()
                    .extracting(TaskOutput::description)
                    .isEqualTo(Optional.empty());
        }

        @Test
        @DisplayName("returns one output per input task, one-to-one")
        void oneToOneMapping() {
            Task t1 = taskWith(new TaskId(), "a", Optional.empty(), TaskStatus.PENDING);
            Task t2 = taskWith(new TaskId(), "b", Optional.empty(), TaskStatus.PENDING);
            Task t3 = taskWith(new TaskId(), "c", Optional.empty(), TaskStatus.PENDING);
            when(repository.findAll()).thenReturn(List.of(t1, t2, t3));

            List<TaskOutput> result = useCase.execute();

            assertThat(result).hasSize(3);
            assertThat(result).extracting(TaskOutput::title)
                    .containsExactly("a", "b", "c");
        }
    }

    @Nested
    @DisplayName("execute() — repository returns no tasks")
    class RepositoryReturnsNone {

        @Test
        @DisplayName("returns an empty list when the repository is empty")
        void returnsEmptyList() {
            when(repository.findAll()).thenReturn(List.of());

            List<TaskOutput> result = useCase.execute();

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("returns an empty list even if repository returns an empty ArrayList")
        void returnsEmptyListForArrayList() {
            when(repository.findAll()).thenReturn(new java.util.ArrayList<>());

            assertThat(useCase.execute()).isEmpty();
        }
    }

    @Nested
    @DisplayName("execute() — interaction with the repository")
    class RepositoryInteraction {

        @Test
        @DisplayName("calls findAll() exactly once")
        void callsFindAllOnce() {
            when(repository.findAll()).thenReturn(List.of());

            useCase.execute();

            verify(repository, times(1)).findAll();
            verifyNoMoreInteractions(repository);
        }

        @Test
        @DisplayName("does not mutate the repository during a read")
        void readOnly() {
            when(repository.findAll()).thenReturn(List.of());

            useCase.execute();

            verify(repository, never()).save(any());
            verify(repository, never()).delete(any());
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("does not mutate the source list returned by the repository")
        void doesNotMutateSourceList() {
            Task t1 = taskWith(new TaskId(), "a", Optional.empty(), TaskStatus.PENDING);
            Task t2 = taskWith(new TaskId(), "b", Optional.empty(), TaskStatus.PENDING);
            java.util.List<Task> source = new java.util.ArrayList<>(List.of(t1, t2));
            when(repository.findAll()).thenReturn(source);

            useCase.execute();

            assertThat(source).containsExactly(t1, t2);
        }

        @Test
        @DisplayName("propagates repository exceptions")
        void propagatesRepositoryFailure() {
            when(repository.findAll()).thenThrow(new IllegalStateException("boom"));

            assertThatThrownBy(() -> useCase.execute())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("boom");
        }
    }

    @Nested
    @DisplayName("execute() — result immutability")
    class ResultImmutability {

        @Test
        @DisplayName("returned list is unmodifiable (Stream.toList() contract)")
        void returnedListIsUnmodifiable() {
            Task task = taskWith(new TaskId(), "t", Optional.empty(), TaskStatus.PENDING);
            when(repository.findAll()).thenReturn(List.of(task));

            List<TaskOutput> result = useCase.execute();

            assertThatThrownBy(() -> result.add(TaskOutput.from(task)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}