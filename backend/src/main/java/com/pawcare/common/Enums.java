package com.pawcare.common;

/** Shared enumerations used across modules. Stored as strings in the database. */
public final class Enums {
    private Enums() {}

    public enum Role { PET_OWNER, DOCTOR, ORG_MANAGER, SELLER, DISEASE_MANAGER, ADMIN }

    public enum VerificationStatus { PENDING, VERIFIED, REJECTED, SUSPENDED }

    public enum OrgType { HOSPITAL, LABORATORY, PHARMACY, WELFARE_HUB, SERVICE_PROVIDER }

    public enum ConsultationType { IN_CLINIC, HOME_VISIT, ONLINE }

    public enum AnimalType { DOG, CAT, BIRD, RABBIT, FISH, HAMSTER, GUINEA_PIG, TURTLE, HORSE, COW, GOAT, OTHER }
}
