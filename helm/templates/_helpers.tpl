{{- define "memo-service.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride }}
{{- else }}
{{- printf "%s-memo-service" .Release.Name }}
{{- end }}
{{- end }}

{{- define "memo-service.labels" -}}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version }}
{{ include "memo-service.selectorLabels" . }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{- define "memo-service.selectorLabels" -}}
app.kubernetes.io/name: memo-service
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{/*
When postgresql.enabled=true the DB host is the in-cluster Service name.
When false the caller must supply db.host via values.
*/}}
{{- define "memo-service.dbHost" -}}
{{- if .Values.postgresql.enabled }}
{{- printf "%s-postgresql" (include "memo-service.fullname" .) }}
{{- else }}
{{- required "db.host is required when postgresql.enabled=false" .Values.db.host }}
{{- end }}
{{- end }}
