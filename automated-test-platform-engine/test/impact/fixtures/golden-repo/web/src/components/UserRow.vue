<template>
  <span class="user-row">{{ user.name }}</span>
</template>

<script lang="ts" setup>
import type {User} from '@/api/user';

interface Props {
  user: User;
}

function formatName(value: User): string {
  return value.name;
}

const props = defineProps<Props>();
</script>
