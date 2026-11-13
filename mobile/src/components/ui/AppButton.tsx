import { Pressable, StyleSheet, Text } from 'react-native';
import { colors, spacing, typography } from '../../theme/tokens';

type AppButtonProps = {
  accessibilityHint?: string;
  disabled?: boolean;
  label: string;
  onPress: () => void;
};

export function AppButton({
  accessibilityHint,
  disabled = false,
  label,
  onPress,
}: AppButtonProps) {
  return (
    <Pressable
      accessibilityHint={accessibilityHint}
      accessibilityRole="button"
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        pressed && !disabled && styles.pressed,
        disabled && styles.disabled,
      ]}
    >
      <Text style={styles.label}>{label}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  button: {
    alignItems: 'center',
    backgroundColor: colors.primary,
    borderRadius: 10,
    justifyContent: 'center',
    minHeight: 48,
    paddingHorizontal: spacing.lg,
  },
  pressed: {
    opacity: 0.82,
  },
  disabled: {
    backgroundColor: colors.disabled,
  },
  label: {
    color: colors.onPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
});
