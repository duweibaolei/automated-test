<template>
  <section class="user-view">
    <UserTable :rows="rows"/>
  </section>
</template>

<script lang="ts" setup>
import type {User} from '@/api/user';

const rows: User[] = [];
</script>
