package todo;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class TaskManager implements Serializable {
    private static final long serialVersionUID = 1L;
    private List<Task> tasks = new ArrayList<>();
    private transient final String STORE_FILE = "tasks.ser";

    // CRUD
    public void addTask(Task t) {
        tasks.add(t);
    }

    public Optional<Task> getById(long id) {
        return tasks.stream().filter(x -> x.getId() == id).findFirst();
    }

    public List<Task> getAll() {
        return new ArrayList<>(tasks);
    }

    public void updateTask(Task updated) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == updated.getId()) {
                tasks.set(i, updated);
                return;
            }
        }
    }

    public void deleteTask(Task t) {
        tasks.removeIf(x -> x.getId() == t.getId());
    }

    public List<Task> getSortedByPriorityDesc() {
        return tasks.stream()
                .sorted(Comparator.comparing(Task::getPriority).reversed())
                .collect(Collectors.toList());
    }

    // Persistence (simple serialization)
    public void saveToFile() throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(STORE_FILE))) {
            oos.writeObject(tasks);
        }
    }

    @SuppressWarnings("unchecked")
    public void loadFromFile() throws IOException, ClassNotFoundException {
        File f = new File(STORE_FILE);
        if (!f.exists()) {
            tasks = new ArrayList<>();
            return;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            tasks = (List<Task>) ois.readObject();
        }
    }
}
