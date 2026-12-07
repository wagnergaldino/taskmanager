package br.net.galdino.taskmanager;

import br.net.galdino.taskmanager.domain.TaskRepository;
import br.net.galdino.taskmanager.domain.TaskRepositoryTest;
import br.net.galdino.taskmanager.infrastructure.repository.InMemoryTaskRepository;
import org.springframework.boot.test.context.SpringBootTest;


@SpringBootTest
class TaskManagerApplicationTests extends TaskRepositoryTest {

    @Override
    protected TaskRepository createRepository() {
        return new InMemoryTaskRepository();
    }

}
