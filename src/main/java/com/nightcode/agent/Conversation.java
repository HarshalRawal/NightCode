package com.nightcode.agent;
import com.nightcode.llm.model.*;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import com.nightcode.llm.model.Message;
import com.nightcode.llm.model.ContentBlock;

@Component
@AllArgsConstructor
public class Conversation {

    private final List<Message> messages = new ArrayList<>();


    public void addUser(List<ContentBlock> content){
        messages.add(Message.builder().role(Role.USER).content(content).build());
    }

    public void addAssistant(List<ContentBlock> content){
        messages.add(Message.builder().role(Role.ASSISTANT).content(content).build());
    }

    public List<Message> messages() {
        return List.copyOf(messages);
    }

    public int size(){
        return  messages.size();
    }

    public void rollbackTo(int size) {
        messages.subList(size, messages.size()).clear();
    }



}
