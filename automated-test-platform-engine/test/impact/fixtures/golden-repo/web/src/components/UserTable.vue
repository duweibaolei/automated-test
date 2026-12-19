<!--
  <IgnoredWidget />
-->
<template>
  <div class="user-table">
    <UserRow v-for="row in rows" :key="row.id" :user="row"/>
  </div>
</template>

<script lang="ts" setup>
import type {User} from '@/api/user';
import UserRow from './UserRow.vue';

interface Props {
  rows: User[];
}

const props = defineProps<Props>();
</script>
