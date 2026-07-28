package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.github.ltprc.gamepal.dto.AddContactRequest;
import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.dto.GetContactsRequest;
import com.github.ltprc.gamepal.dto.RemoveContactRequest;
import com.github.ltprc.gamepal.service.ContactService;
import com.github.ltprc.gamepal.util.ErrorUtil;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;

@Service
public class ContactServiceImpl implements ContactService {
    private Map<String, Set<String>> contactMap = new ConcurrentHashMap<>(); // userCode, message queue

    @Override
    public GameResponse addContact(AddContactRequest request) {
        GameResponse rst = GameResponse.success();
        String userCode = request.getUserCode();
        String nextUserCode = request.getNextUserCode();
        if (!contactMap.containsKey(userCode)) {
            contactMap.put(userCode, new ConcurrentSkipListSet<>());
        }
        Set<String> contacts = contactMap.get(userCode);
        if (null != contacts) {
            contacts.add(nextUserCode);
        }
        return rst;
    }

    @Override
    public GameResponse removeContact(RemoveContactRequest request) {
        GameResponse rst = GameResponse.success();
        String userCode = request.getUserCode();
        String nextUserCode = request.getNextUserCode();
        Set<String> contacts = contactMap.get(userCode);
        if (null == contacts || !contacts.contains(nextUserCode)) {
            return GameResponse.error(ErrorUtil.ERROR_1011);
        }
        contacts.remove(nextUserCode);
        return rst;
    }

    @Override
    public GameResponse getAllContacts(GetContactsRequest request) {
        GameResponse rst = GameResponse.success();
        String userCode = request.getUserCode();
        JSONArray contacts = new JSONArray();
        Set<String> userContacts = contactMap.get(userCode);
        if (null != userContacts) {
            contacts.addAll(userContacts);
        }
        rst.put("contacts", contacts);
        return rst;
    }
}
