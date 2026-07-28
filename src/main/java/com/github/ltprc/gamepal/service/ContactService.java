package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.AddContactRequest;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.GetContactsRequest;
import com.github.ltprc.gamepal.dto.RemoveContactRequest;

public interface ContactService {

    UserResponse addContact(AddContactRequest request);

    UserResponse removeContact(RemoveContactRequest request);

    UserResponse getAllContacts(GetContactsRequest request);
}
