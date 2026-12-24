'use client';

import { TextInput, type ElementProps, type TextInputProps } from '@mantine/core';
import type { ChangeEvent } from 'react';

import { formatPhoneInput } from './phone';

type PhoneInputProps = TextInputProps & ElementProps<'input', keyof TextInputProps>;

/**
 * Phone field that accepts only the 8 digits and adds the dash on its own (9999-9999).
 * Pasting "+504 9999-9999" keeps the 8 digits. Works with Mantine forms in uncontrolled mode.
 */
export function PhoneInput({ onChange, placeholder = '9999-9999', ...props }: PhoneInputProps) {
  function handleChange(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget;
    const formatted = formatPhoneInput(input.value);
    if (formatted !== input.value) {
      const caret = input.selectionStart ?? input.value.length;
      const digitsBeforeCaret = input.value.slice(0, caret).replace(/\D/g, '').length;
      input.value = formatted;
      let position = 0;
      for (let seen = 0; position < formatted.length && seen < digitsBeforeCaret; position++) {
        if (/\d/.test(formatted[position])) seen++;
      }
      input.setSelectionRange(position, position);
    }
    onChange?.(event);
  }

  return <TextInput type="tel" inputMode="tel" placeholder={placeholder} {...props} onChange={handleChange} />;
}
