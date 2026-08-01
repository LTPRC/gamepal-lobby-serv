package com.github.ltprc.gamepal.model.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private int type;
    private int range;
    private int scope;
    private String fromBlockId;
    private String toBlockId;
    private String content;

    public Message(Message message) {
        this.type = message.getType();
        this.range = message.getRange();
        this.scope = message.getScope();
        this.fromBlockId = message.getFromBlockId();
        this.toBlockId = message.getToBlockId();
        this.content = message.getContent();
    }
}
