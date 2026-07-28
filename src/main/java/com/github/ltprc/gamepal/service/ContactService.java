package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.AddContactRequest;
import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.dto.GetContactsRequest;
import com.github.ltprc.gamepal.dto.RemoveContactRequest;

public interface ContactService {

    GameResponse addContact(AddContactRequest request);

    GameResponse removeContact(RemoveContactRequest request);

    GameResponse getAllContacts(GetContactsRequest request);
}
