import type { Field } from '../../components/forms/FormDialog';
import { ANIMAL_TYPES } from '../../utils/format';

export const PET_FIELDS: Field[] = [
  { name: 'name', label: 'Pet name', required: true },
  { name: 'animalType', label: 'Animal type', type: 'select', options: ANIMAL_TYPES, required: true },
  { name: 'breed', label: 'Breed' },
  { name: 'gender', label: 'Gender', type: 'select', options: ['MALE', 'FEMALE', 'UNKNOWN'] },
  { name: 'dateOfBirth', label: 'Date of birth (or estimate)', type: 'date' },
  { name: 'weightKg', label: 'Weight (kg)', type: 'number' },
  { name: 'colour', label: 'Colour' },
  { name: 'microchipNumber', label: 'Microchip / ID number' },
  { name: 'allergies', label: 'Allergies', type: 'textarea' },
  { name: 'existingConditions', label: 'Existing medical conditions', type: 'textarea' },
  { name: 'currentMedications', label: 'Current medications', type: 'textarea' },
];
