import { createPinia } from 'pinia';

/** 全局 Pinia 实例，main.ts 与路由守卫共用。 */
export const pinia = createPinia();

export default pinia;
