package com.nightcode.tools;

import com.nightcode.llm.model.ToolDefinition;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ToolRegistry {
    private final Permission permission;
    private final Map<String, Tool> tools;

    public ToolRegistry(List<Tool> toolList,Permission permission){
        this.tools = new HashMap<>();
        toolList.forEach(tool -> tools.put(tool.name(),tool));
        this.permission = permission;
    }

    public List<ToolDefinition> definitions(){
        List<ToolDefinition> definitions = new ArrayList<>();
        tools.forEach((name,tool)->{
            definitions.addLast(ToolDefinition.builder()
                    .name(tool.name())
                    .description(tool.description())
                    .inputSchema(tool.inputSchema()).build());
        });
        return definitions;
    };

    public ToolResult execute(String name, JsonNode input){
        Tool tool = tools.get(name);
        if(tool==null) {
            return ToolResult.builder()
                    .content("Tool Not Found")
                    .isError(true)
                    .build();
        }
        try {
            if(tool.needsPermission() && !permission.ask(name + " " + tool.preview(input))){
                return ToolResult.builder()
                        .isError(true)
                        .content("User denied the tool use")
                        .build();
            }
            if(!tool.needsPermission()){
                System.out.println("[tool] " + name + " " + input);
            }
            return tool.execute(input);
        } catch (RuntimeException e) {
            return ToolResult.builder()
                    .content("Tool " + name + " failed: " + e.getMessage())
                    .isError(true)
                    .build();
        }
    }
}
