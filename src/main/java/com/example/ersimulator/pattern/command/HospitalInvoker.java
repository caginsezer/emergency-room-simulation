package com.example.ersimulator.pattern.command;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class HospitalInvoker {
    private final List<HospitalCommand> commandHistory = new ArrayList<>();

    public void executeCommand(HospitalCommand command) {
        command.execute();
        commandHistory.add(command);
    }

    public List<HospitalCommand> getHistory() {
        return commandHistory;
    }
}
