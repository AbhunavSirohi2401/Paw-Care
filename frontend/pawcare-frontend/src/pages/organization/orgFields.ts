import type { Field } from '../../components/forms/FormDialog';
import { ANIMAL_TYPES } from '../../utils/format';

export const ORG_FIELDS: Field[] = [
  { name: 'type', label: 'Organisation type', type: 'select', required: true,
    options: [{ value: 'HOSPITAL', label: 'Veterinary hospital / clinic' }, { value: 'LABORATORY', label: 'Diagnostic laboratory' },
      { value: 'PHARMACY', label: 'Veterinary pharmacy' }, { value: 'WELFARE_HUB', label: 'Animal welfare hub / shelter' },
      { value: 'SERVICE_PROVIDER', label: 'Grooming / training / boarding' }] },
  { name: 'name', label: 'Name', required: true },
  { name: 'registrationNumber', label: 'Registration / licence number', helper: 'Checked by PawCare admins during verification' },
  { name: 'phone', label: 'Phone' },
  { name: 'email', label: 'Email', type: 'email' },
  { name: 'address', label: 'Address', full: true },
  { name: 'city', label: 'City', required: true },
  { name: 'state', label: 'State' },
  { name: 'website', label: 'Website' },
  { name: 'openingHours', label: 'Opening hours' },
  { name: 'animalTypes', label: 'Animals served', type: 'multiselect', options: ANIMAL_TYPES },
  { name: 'description', label: 'Description', type: 'textarea' },
  { name: 'emergencyServices', label: '24x7 emergency', type: 'checkbox' },
  { name: 'homeService', label: 'Home service', type: 'checkbox' },
  { name: 'onlineConsultation', label: 'Online consultation', type: 'checkbox' },
];

/** Facilities entered as comma separated text in the form. */
export const toOrgBody = (v: Record<string, unknown>) => ({
  ...v, facilities: String(v.facilitiesText ?? '').split(',').map((s) => s.trim()).filter(Boolean),
});
