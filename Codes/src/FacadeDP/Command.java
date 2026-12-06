package FacadeDP;

// Command pattern: one unit of work that the CommandInvoker runs
@FunctionalInterface
public interface Command<T> {

    T execute();
}
