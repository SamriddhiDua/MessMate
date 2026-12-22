export function recommendationProviderLabel(provider) {
  if (provider === 'GEMINI') return 'Gemini recommendation';
  if (provider === 'RULE_BASED') return 'Rule-based fallback';
  return 'Recommendation source unavailable';
}

export function recommendationStatus({loading,error,result}) {
  if (loading) return 'Generating recommendation…';
  if (error) return 'Recommendation unavailable. Please try again.';
  return result ? recommendationProviderLabel(result.provider) : 'Generate a recommendation';
}
