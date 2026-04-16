import { ElMessageBox } from 'element-plus'

export const confirmDeleteAction = async (message, title = '删除确认') => {
  try {
    await ElMessageBox.confirm(message, title, {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      closeOnClickModal: false,
      closeOnPressEscape: true,
      autofocus: false,
    })
    return true
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return false
    }
    throw error
  }
}
