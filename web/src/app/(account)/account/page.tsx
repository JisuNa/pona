import { redirect } from 'next/navigation'

// Live /account opens the order list.
export default function Page() {
  redirect('/account/orders')
}
