import type { Field } from '../../components/forms/FormDialog';
import { MARKET_TYPES } from '../../utils/format';

export const LISTING_FIELDS: Field[] = [
  { name: 'title', label: 'Title', required: true, full: true },
  { name: 'animalType', label: 'Animal', type: 'select', required: true, options: MARKET_TYPES },
  { name: 'breed', label: 'Breed' },
  { name: 'ageMonths', label: 'Age (months)', type: 'number' },
  { name: 'gender', label: 'Gender', type: 'select', options: ['MALE', 'FEMALE', 'PAIR', 'MIXED'] },
  { name: 'city', label: 'City', required: true },
  { name: 'state', label: 'State' },
  { name: 'price', label: 'Price (INR)', type: 'number' },
  { name: 'contactPhone', label: 'Contact phone', type: 'tel' },
  { name: 'healthInfo', label: 'Health & vaccination details', type: 'textarea', required: true },
  { name: 'description', label: 'Description', type: 'textarea' },
  { name: 'vaccinated', label: 'Vaccinated as per age', type: 'checkbox' },
  { name: 'saveAsDraft', label: 'Save as draft (do not submit for review yet)', type: 'checkbox' },
];
