package com.nicolas.oncall.ai.tools;

import org.springframework.stereotype.Component;

import com.nicolas.oncall.runbook.RunbookService;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

@Component
public class RunbookTools {

    private final RunbookService runbookService;

    public RunbookTools(RunbookService runbookService) {
        this.runbookService = runbookService;
    }

    @Tool("Searches the team runbooks with a semantic query describing the problem, for example the error message found in the logs. Returns matching runbook excerpts with the runbook name, or says that no runbook matches.")
    public String searchRunbooks(@P("Description of the problem, ideally including the main error message") String query) {
        return runbookService.search(query);
    }
}
