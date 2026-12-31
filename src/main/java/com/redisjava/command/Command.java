package com.redisjava.command;

import java.util.List;
import java.util.Objects;

public record Command(String name, List<String> args) {
    public Command {
        Objects.requireNonNull(name, "name must not be null");
        args = List.copyOf(Objects.requireNonNull(args, "args must not be null"));
    }
}
