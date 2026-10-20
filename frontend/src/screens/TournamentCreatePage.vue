<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '../components/NavBar.vue'
import PillButton from '../components/PillButton.vue'
import type { NavTab } from '../data/nav'
import { tournamentApi } from '../sections/tournament/tournamentApi'
import type { ParticipantType } from '../sections/tournament/participantType'
import { ColumnMaxSize, ColumnMinSize } from '../config/columnSizes'
import { extractErrorMessage } from '../helpers/apiErrors'

// set only when editing (route /tournaments/:tournamentId/edit), create page has no id
const props = defineProps<{
  tournamentId?: string
}>()
const isEdit = !!props.tournamentId

const activeTab: NavTab = 'tournaments'
const router = useRouter()

const title = ref('')
const sport = ref('')
const participantType = ref<ParticipantType>('SOLO')
// only meaningful (and only sent) when participantType is TEAM - the backend
// rejects anything else: peopleInTeam must be set iff participantType == TEAM
const peopleInTeam = ref<number | null>(null)
const prize = ref('')
const description = ref('')

function selectParticipantType(type: ParticipantType) {
  participantType.value = type
  if (type === 'SOLO') peopleInTeam.value = null
}

// plain text inputs instead of the native <input type="datetime-local">
// picker (its calendar/clock widget) - typed by hand as "YYYY-MM-DD HH:mm"
const DATE_TIME_FORMAT = 'YYYY-MM-DD HH:mm'
const DATE_TIME_PATTERN = /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/

function toDateTimeText(date: Date): string {
  const pad = (n: number) => n.toString().padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

// parses the "YYYY-MM-DD HH:mm" text, or null if it doesn't match that shape
// (used both for start<end validation and for turning it into what the
// backend expects)
function parseDateTimeText(value: string): Date | null {
  const trimmed = value.trim()
  if (!DATE_TIME_PATTERN.test(trimmed)) return null
  const date = new Date(trimmed.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

// prefilled with a sensible default range (now -> +7 days) per the
// assignment's "prefill dates when it makes sense" guidance - still editable
const now = new Date()
const weekLater = new Date(now.getTime() + 7 * 24 * 60 * 60 * 1000)
const startDate = ref(toDateTimeText(now))
const endDate = ref(toDateTimeText(weekLater))

// "YYYY-MM-DD HH:mm" -> what the backend's LocalDateTime expects - only
// called after validate() already confirmed the text parses cleanly
function toBackendDateTime(value: string): string {
  return `${value.trim().replace(' ', 'T')}:00`
}

const confirming = ref(false)

// edit mode: fill the form with the current values
onMounted(async () => {
  if (!props.tournamentId) return
  try {
    const t = await tournamentApi.getById(props.tournamentId)
    title.value = t.title
    sport.value = t.sport
    participantType.value = t.participantType
    peopleInTeam.value = t.peopleInTeam
    prize.value = t.prize
    description.value = t.description ?? ''
    startDate.value = toDateTimeText(new Date(t.startDate))
    endDate.value = toDateTimeText(new Date(t.endDate))
  } catch (e) {
    console.error('failed to load tournament', e)
    alert('Failed to load tournament')
    router.push({ name: 'tournaments' })
  }
})

// mirrors the backend's own validation (`CreateTournamentRequest` in TournamentBodyClasses.kt,
// sizes from config/columnSizes.ts) so Confirm fails fast with a clear message instead of
// round-tripping a 400
function validate(): string | null {
  const min = ColumnMinSize.Tournament
  const max = ColumnMaxSize.Tournament
  // title, sport and participant type can't be changed after creation (read only in edit)
  const titleLength = title.value.trim().length
  if (!isEdit && (titleLength < min.TITLE || titleLength > max.TITLE)) {
    return `Title must be ${min.TITLE}-${max.TITLE} characters`
  }
  const sportLength = sport.value.trim().length
  if (!isEdit && (sportLength < min.SPORT || sportLength > max.SPORT)) {
    return `Sport must be ${min.SPORT}-${max.SPORT} characters`
  }
  const start = parseDateTimeText(startDate.value)
  const end = parseDateTimeText(endDate.value)
  if (!start) return `Start date must be in format ${DATE_TIME_FORMAT}`
  if (!end) return `End date must be in format ${DATE_TIME_FORMAT}`
  if (start >= end) return 'Start date must be before end date'
  const prizeLength = prize.value.trim().length
  if (prizeLength < min.PRIZE || prizeLength > max.PRIZE) {
    return `Prize must be ${min.PRIZE}-${max.PRIZE} characters`
  }
  if (!isEdit && participantType.value === 'TEAM') {
    const count = peopleInTeam.value
    if (!count || count < min.PEOPLE_IN_TEAM_MIN || count > max.PEOPLE_IN_TEAM_MAX) {
      return `People per team must be between ${min.PEOPLE_IN_TEAM_MIN} and ${max.PEOPLE_IN_TEAM_MAX}`
    }
  }
  if (description.value.trim().length > max.DESCRIPTION) {
    return `Description must be at most ${max.DESCRIPTION} characters`
  }
  return null
}

async function confirm() {
  const error = validate()
  if (error) {
    alert(error)
    return
  }

  confirming.value = true
  try {
    if (props.tournamentId) {
      // backend edits description, prize and schedule separately
      await tournamentApi.changeDescription(props.tournamentId, {
        description: description.value.trim() ? description.value.trim() : null,
      })
      await tournamentApi.changePrize(props.tournamentId, { prize: prize.value.trim() })
      await tournamentApi.changeSchedule(props.tournamentId, {
        startDate: toBackendDateTime(startDate.value),
        endDate: toBackendDateTime(endDate.value),
      })
      router.push({ name: 'tournamentInfo', params: { tournamentId: props.tournamentId } })
      return
    }
    const tournament = await tournamentApi.create({
      title: title.value.trim(),
      sport: sport.value.trim(),
      description: description.value.trim() ? description.value.trim() : null,
      participantType: participantType.value,
      peopleInTeam: participantType.value === 'TEAM' ? peopleInTeam.value : null,
      startDate: toBackendDateTime(startDate.value),
      endDate: toBackendDateTime(endDate.value),
      prize: prize.value.trim(),
    })
    // TournamentInfoPage is being built separately - this just hands off the
    // newly created tournament's id to it
    router.push({ name: 'tournamentInfo', params: { tournamentId: tournament.id } })
  } catch (e) {
    console.error('failed to save tournament', e)
    alert(extractErrorMessage(e, isEdit ? 'Failed to save tournament' : 'Failed to create tournament'))
  } finally {
    confirming.value = false
  }
}

// nothing is persisted before Confirm, so cancelling is just leaving
function cancel() {
  if (props.tournamentId) router.push({ name: 'tournamentInfo', params: { tournamentId: props.tournamentId } })
  else router.push({ name: 'tournaments' })
}
</script>

<template>
  <div class="tournament-create-page">
    <NavBar :active="activeTab" />

    <main class="tournament-create-main">
      <div class="tournament-create-title-wrap">
        <input
          v-model="title"
          type="text"
          class="tournament-create-title"
          placeholder="Tournament name"
          maxlength="32"
          :disabled="isEdit"
        />
        <span class="tournament-create-required tournament-create-title-star">*</span>
      </div>

      <div class="tournament-create-columns">
        <section class="tournament-create-panel">
          <h2 class="tournament-create-panel-title">General</h2>

          <label class="tournament-create-field">
            <span class="tournament-create-label">Sport <span class="tournament-create-required">*</span></span>
            <input v-model="sport" type="text" placeholder="e.g. Chess" maxlength="32" :disabled="isEdit" />
          </label>

          <div class="tournament-create-field">
            <span class="tournament-create-label">
              Participant type <span class="tournament-create-required">*</span>
            </span>
            <div class="tournament-create-type-toggle">
              <PillButton
                label="Solo"
                :active="participantType === 'SOLO'"
                :disabled="isEdit"
                @click="selectParticipantType('SOLO')"
              />
              <PillButton
                label="Team"
                :active="participantType === 'TEAM'"
                :disabled="isEdit"
                @click="selectParticipantType('TEAM')"
              />
            </div>
          </div>

          <label v-if="participantType === 'TEAM'" class="tournament-create-field">
            <span class="tournament-create-label">
              People per team <span class="tournament-create-required">*</span>
            </span>
            <input
              v-model.number="peopleInTeam"
              type="number"
              min="1"
              max="16"
              placeholder="1-16"
              class="tournament-create-no-spinner"
              :disabled="isEdit"
            />
          </label>
        </section>

        <section class="tournament-create-panel">
          <h2 class="tournament-create-panel-title">Schedule &amp; prize</h2>

          <label class="tournament-create-field">
            <span class="tournament-create-label">Start date <span class="tournament-create-required">*</span></span>
            <input v-model="startDate" type="text" placeholder="YYYY-MM-DD HH:mm" />
          </label>

          <label class="tournament-create-field">
            <span class="tournament-create-label">End date <span class="tournament-create-required">*</span></span>
            <input v-model="endDate" type="text" placeholder="YYYY-MM-DD HH:mm" />
          </label>

          <label class="tournament-create-field">
            <span class="tournament-create-label">Prize <span class="tournament-create-required">*</span></span>
            <input v-model="prize" type="text" placeholder="e.g. 500 EUR" maxlength="64" />
          </label>
        </section>
      </div>

      <section class="tournament-create-panel">
        <label class="tournament-create-field">
          <span class="tournament-create-label">
            Description <span class="tournament-create-optional">(optional)</span>
          </span>
          <textarea
            v-model="description"
            maxlength="512"
            rows="4"
            placeholder="What's this tournament about?"
          ></textarea>
        </label>
      </section>
    </main>

    <div class="tournament-create-actions">
      <button type="button" class="tournament-create-cancel" @click="cancel">Cancel</button>
      <button
        type="button"
        class="tournament-create-confirm"
        :disabled="confirming"
        @click="confirm"
      >
        {{ isEdit ? 'Save' : 'Confirm' }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.tournament-create-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.tournament-create-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 32px 100px;
  /* leaves room so the fixed Cancel/Confirm bar never overlaps the last field */
  padding-bottom: 96px;
}

.tournament-create-title-wrap {
  position: relative;
}

.tournament-create-title-star {
  position: absolute;
  top: 50%;
  left: 18px;
  transform: translateY(-50%);
  font-size: 28px;
  pointer-events: none;
}

.tournament-create-title {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  padding: 14px 18px 14px 40px;
  font: inherit;
  font-size: 28px;
  font-weight: 700;
}

.tournament-create-columns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  align-items: start;
}

.tournament-create-panel {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tournament-create-panel-title {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--color-text-muted);
}

.tournament-create-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tournament-create-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-muted);
}

.tournament-create-required {
  color: var(--color-live);
}

.tournament-create-optional {
  font-weight: 400;
  font-style: italic;
}

.tournament-create-field input,
.tournament-create-field textarea {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-bg);
  color: var(--color-text);
  padding: 10px 14px;
  font: inherit;
}

.tournament-create-field textarea {
  resize: vertical;
  min-height: 90px;
}

.tournament-create-type-toggle {
  display: flex;
  gap: 12px;
}

/* hides the browser's native up/down stepper - manual typing only */
.tournament-create-no-spinner::-webkit-inner-spin-button,
.tournament-create-no-spinner::-webkit-outer-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

.tournament-create-no-spinner {
  -moz-appearance: textfield;
  appearance: textfield;
}

.tournament-create-actions {
  position: fixed;
  right: 100px;
  bottom: 32px;
  display: flex;
  gap: 16px;
}

.tournament-create-cancel {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  font-weight: 700;
  padding: 12px 32px;
  cursor: pointer;
}

.tournament-create-confirm {
  border: none;
  border-radius: var(--radius);
  background: var(--color-primary);
  color: var(--color-primary-text);
  font: inherit;
  font-weight: 700;
  padding: 12px 32px;
  cursor: pointer;
}

.tournament-create-confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 900px) {
  .tournament-create-main {
    padding: 24px;
    padding-bottom: 96px;
  }

  .tournament-create-columns {
    grid-template-columns: 1fr;
  }

  .tournament-create-actions {
    right: 24px;
  }
}
</style>
