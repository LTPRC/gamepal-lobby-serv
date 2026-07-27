package com.github.ltprc.gamepal.service;

import org.springframework.http.ResponseEntity;

import javax.servlet.http.HttpServletRequest;

public interface ContactService {

    ResponseEntity addContact(HttpServletRequest request);

    ResponseEntity removeContact(HttpServletRequest request);

    ResponseEntity getAllContacts(HttpServletRequest request);
}
