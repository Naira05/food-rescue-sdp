package CommandDP;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

// Remote
public class CommandInvoker {
    private final Stack<DonationCommand> history = new Stack<>();

    public void execute(DonationCommand cmd) {
        cmd.execute();
        history.push(cmd);
    }

    //@return false if there is nothing to undo
    public boolean undo() {
        if (history.isEmpty()) {
            return false;
        }
        history.peek().undo();
        history.pop();
        return true;
    }

    //Returns a read-only copy, oldest command first
    public List<DonationCommand> getHistory() {
        return List.copyOf(new ArrayList<>(history));
    }
}