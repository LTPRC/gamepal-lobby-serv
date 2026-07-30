package com.github.ltprc.gamepal.model.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private Integer type; // 0-printed 1-voice
    private Integer scope; // 0-global 1-individual
    private String fromBlockId;
    private String toBlockId;
    private String content;

    public Message(Message message) {
        this.type = message.getType();
        this.scope = message.getScope();
        this.fromBlockId = message.getFromBlockId();
        this.toBlockId = message.getToBlockId();
        this.content = message.getContent();
    }
}
