<script setup>
import { onLaunch } from '@dcloudio/uni-app'
import { useAppStore } from '@/store/app'

onLaunch(() => {
  useAppStore().loadBranding().catch(() => {})
})
</script>

<style>
@import './styles/base.css';
</style>
