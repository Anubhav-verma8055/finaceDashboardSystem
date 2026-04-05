package com.example.financedashboard.common.audit;

import com.example.financedashboard.common.security.AuthenticatedUser;
import com.example.financedashboard.common.security.SecurityUtils;
import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.Authentication;

public class AuditRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        AuditRevisionEntity entity = (AuditRevisionEntity) revisionEntity;
        Authentication authentication = SecurityUtils.authentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            entity.setUsername(user.email());
        } else if (authentication != null) {
            entity.setUsername(authentication.getName());
        } else {
            entity.setUsername("system");
        }
    }
}
