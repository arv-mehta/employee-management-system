import { SafeAreaView } from 'react-native-safe-area-context';
import { StyleSheet, Text, View } from 'react-native';
import { colors, spacing, typography } from '../theme/tokens';

export default function HomeScreen() {
  return (
    <SafeAreaView style={styles.safeArea}>
      <View style={styles.content}>
        <Text style={styles.eyebrow}>EMPLOYEE MANAGEMENT</Text>
        <Text style={styles.title}>BuildTrack</Text>
        <Text style={styles.description}>
          Your team, work and people operations in one place.
        </Text>
        <View style={styles.foundationCard}>
          <Text style={styles.cardTitle}>Android-first foundation</Text>
          <Text style={styles.cardBody}>
            The mobile workspace is ready for secure, role-based workflows.
          </Text>
        </View>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
    backgroundColor: colors.background,
  },
  content: {
    flex: 1,
    justifyContent: 'center',
    padding: spacing.xl,
  },
  eyebrow: {
    color: colors.primary,
    fontSize: typography.eyebrow,
    fontWeight: '700',
    letterSpacing: 1.2,
  },
  title: {
    color: colors.text,
    fontSize: typography.title,
    fontWeight: '700',
    marginTop: spacing.sm,
  },
  description: {
    color: colors.mutedText,
    fontSize: typography.body,
    lineHeight: 24,
    marginTop: spacing.sm,
  },
  foundationCard: {
    backgroundColor: colors.surface,
    borderColor: colors.border,
    borderRadius: 16,
    borderWidth: 1,
    marginTop: spacing.xl,
    padding: spacing.lg,
  },
  cardTitle: {
    color: colors.text,
    fontSize: typography.heading,
    fontWeight: '600',
  },
  cardBody: {
    color: colors.mutedText,
    fontSize: typography.body,
    lineHeight: 22,
    marginTop: spacing.xs,
  },
});
