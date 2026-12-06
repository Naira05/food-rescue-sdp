package FacadeDP;

import java.util.ArrayList;
import java.util.List;

// Command pattern: Invoker. Runs every command the facade builds and keeps a history of them.
public class CommandInvoker {

    private final List<String> history = new ArrayList<>();

    public <T> T invoke(String name, Command<T> command) {
        if (command == null) {
            throw new IllegalArgumentException("Command is required");
        }
        T result = command.execute();
        history.add(name); // recorded only when the command succeeded
        return result;
    }

    public List<String> getHistory() {
        return List.copyOf(history);
    }
}
