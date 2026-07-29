package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSONArray;
import com.github.ltprc.gamepal.dto.AddContactRequest;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.GetContactsRequest;
import com.github.ltprc.gamepal.dto.RemoveContactRequest;
import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.service.ContactService;
import com.github.ltprc.gamepal.util.ErrorUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

@Service
public class ContactServiceImpl implements ContactService {

    @Autowired
    private GlobalDataRegistry globalDataRegistry;

    @Override
    public UserResponse addContact(AddContactRequest request) {
        UserResponse rst = UserResponse.success();
        String userCode = request.getUserCode();
        String nextUserCode = request.getNextUserCode();
        Map<String, Set<String>> contactMap = globalDataRegistry.getContactMap();
        if (!contactMap.containsKey(userCode)) {
            contactMap.put(userCode, new ConcurrentSkipListSet<>());
        }
        Set<String> contacts = globalDataRegistry.getContactMap().get(userCode);
        if (null != contacts) {
            contacts.add(nextUserCode);
        }
        return rst;
    }

    @Override
    public UserResponse removeContact(RemoveContactRequest request) {
        UserResponse rst = UserResponse.success();
        String userCode = request.getUserCode();
        String nextUserCode = request.getNextUserCode();
        Set<String> contacts = globalDataRegistry.getContactMap().get(userCode);
        if (null == contacts || !contacts.contains(nextUserCode)) {
            return UserResponse.error(ErrorUtil.ERROR_1011);
        }
        contacts.remove(nextUserCode);
        return rst;
    }

    @Override
    public UserResponse getAllContacts(GetContactsRequest request) {
        UserResponse rst = UserResponse.success();
        String userCode = request.getUserCode();
        JSONArray contacts = new JSONArray();
        Set<String> userContacts = globalDataRegistry.getContactMap().get(userCode);
        if (null != userContacts) {
            contacts.addAll(userContacts);
        }
        rst.put("contacts", contacts);
        return rst;
    }
}
