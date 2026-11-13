import { fireEvent, render } from '@testing-library/react-native';
import { describe, expect, it, jest } from '@jest/globals';
import { AppButton } from './AppButton';

describe('AppButton', () => {
  it('exposes an accessible button and calls its handler', async () => {
    const onPress = jest.fn();
    const { getByRole } = await render(
      <AppButton label="Save changes" onPress={onPress} />,
    );

    fireEvent.press(getByRole('button', { name: 'Save changes' }));

    expect(onPress).toHaveBeenCalledTimes(1);
  });

  it('does not call its handler when disabled', async () => {
    const onPress = jest.fn();
    const { getByRole } = await render(
      <AppButton disabled label="Save changes" onPress={onPress} />,
    );

    fireEvent.press(getByRole('button', { name: 'Save changes' }));

    expect(onPress).not.toHaveBeenCalled();
  });
});
