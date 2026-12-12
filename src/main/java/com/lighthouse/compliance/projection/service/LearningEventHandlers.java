package com.lighthouse.compliance.projection.service;

import com.lighthouse.compliance.platform.messaging.EventHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LearningEventHandlers {

    @Bean
    EventHandler certificationValidated(CertificationProjector projector) {
        return new RoutedEventHandler("learning.certification.validated", projector::project);
    }

    @Bean
    EventHandler certificationRejected(CertificationProjector projector) {
        return new RoutedEventHandler("learning.certification.rejected", projector::project);
    }

    @Bean
    EventHandler certificationExpired(CertificationProjector projector) {
        return new RoutedEventHandler("learning.certification.expired", projector::project);
    }

    @Bean
    EventHandler assignmentCreated(AssignmentProjector projector) {
        return new RoutedEventHandler("learning.assignment.created", projector::project);
    }

    @Bean
    EventHandler assignmentUpdated(AssignmentProjector projector) {
        return new RoutedEventHandler("learning.assignment.updated", projector::project);
    }

    @Bean
    EventHandler courseChanged(CourseProjector projector) {
        return new RoutedEventHandler("learning.course.changed", projector::project);
    }

    @Bean
    EventHandler requestChanged(RequestProjector projector) {
        return new RoutedEventHandler("learning.request.changed", projector::project);
    }
}
