import { useState } from 'react'
import { paymentApi } from '../api/physioApi'
import { errorMessage } from '../api/client'
import { ErrorNotice } from './PageState'

let razorpayLoader
function loadRazorpay() {
  if (window.Razorpay) return Promise.resolve(true)
  razorpayLoader ??= new Promise((resolve) => {
    const script = document.createElement('script')
    script.src = 'https://checkout.razorpay.com/v1/checkout.js'
    script.onload = () => resolve(true)
    script.onerror = () => {
      script.remove()
      razorpayLoader = null
      resolve(false)
    }
    document.body.appendChild(script)
  })
  return razorpayLoader
}

export default function PaymentPanel({ appointment, onComplete }) {
  const [error, setError] = useState('')
  const [processing, setProcessing] = useState(false)

  async function onlinePayment() {
    setError(''); setProcessing(true)
    try {
      const order = await paymentApi.createOrder(appointment.appointmentId)
      if (!await loadRazorpay()) throw new Error('Unable to load Razorpay Checkout. Please try again.')
      const checkout = new window.Razorpay({
        key: order.razorpayKeyId,
        amount: Math.round(Number(order.amount) * 100),
        currency: order.currency,
        name: 'PhysioConnect',
        description: `Appointment ${order.appointmentReferenceNo}`,
        order_id: order.razorpayOrderId,
        handler: async (result) => {
          try {
            await paymentApi.verify(result)
            onComplete({ status: 'SUCCESS', paymentMethod: 'RAZORPAY' })
          } catch (verifyError) { setError(errorMessage(verifyError)) }
          finally { setProcessing(false) }
        },
        modal: { ondismiss: () => setProcessing(false) },
        theme: { color: '#087d7c' },
      })
      checkout.open()
    } catch (err) { setError(errorMessage(err)); setProcessing(false) }
  }

  async function clinicPayment() {
    setError(''); setProcessing(true)
    try {
      await paymentApi.payAtClinic(appointment.appointmentId)
      onComplete({ status: 'PENDING', paymentMethod: 'PAY_AT_CLINIC' })
    } catch (err) { setError(errorMessage(err)) }
    finally { setProcessing(false) }
  }

  return <div className="card"><h2 className="text-xl font-bold">Choose payment method</h2><p className="mt-2 text-sm text-slate-500">Your appointment is held temporarily while you complete this step.</p><div className="mt-5 rounded-xl bg-slate-50 p-4"><span className="text-sm text-slate-500">Appointment total</span><strong className="ml-2 text-xl text-ink">₹{appointment.amount}</strong></div><div className="mt-5 grid gap-3"><button disabled={processing} className="btn-primary" onClick={onlinePayment}>{processing ? 'Processing...' : 'Pay securely with Razorpay'}</button><button disabled={processing} className="btn-secondary" onClick={clinicPayment}>{processing ? 'Processing...' : 'Pay at clinic'}</button></div><ErrorNotice message={error} /></div>
}