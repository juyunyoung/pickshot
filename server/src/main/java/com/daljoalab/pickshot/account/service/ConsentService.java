package com.daljoalab.pickshot.account.service;

import com.daljoalab.pickshot.account.dto.ConsentRequest;
import com.daljoalab.pickshot.account.repository.ConsentRepository;
import org.springframework.stereotype.Service;

@Service
public class ConsentService {

    private final ConsentRepository consents;

    public ConsentService(ConsentRepository consents) {
        this.consents = consents;
    }

    public void record(String uid, ConsentRequest req) {
        consents.append(uid, req.items().stream()
                .map(i -> new ConsentRepository.Consent(i.type(), i.version(), i.granted()))
                .toList());
    }
}
